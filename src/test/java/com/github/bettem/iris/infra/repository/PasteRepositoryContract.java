package com.github.bettem.iris.infra.repository;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.repository.PasteRepository;
import com.github.bettem.iris.infra.mapper.H2PasteMapper;
import com.github.bettem.iris.infra.mapper.SqlitePasteMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Behaviour every {@link PasteRepository} must have, run against a real database for each engine.
 * All repositories and mappers are imported; {@code app.database.engine} decides which one is wired,
 * so this also checks the engine switch. Liquibase creates the schema.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SqlitePasteRepository.class, H2PasteRepository.class, SqlitePasteMapper.class, H2PasteMapper.class})
abstract class PasteRepositoryContract {

    @Autowired
    protected PasteRepository repository;

    @Autowired
    protected JdbcTemplate jdbc;

    /** The repository implementation the engine under test should select. */
    protected abstract Class<? extends PasteRepository> expectedImplementation();

    @Test
    @DisplayName("the configured engine selects the matching repository")
    void selectsRepositoryForEngine() {
        assertThat(repository).isInstanceOf(expectedImplementation());
    }

    @Test
    @DisplayName("Liquibase has created the pastes table")
    void schemaIsMigrated() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pastes", Integer.class)).isZero();
    }

    @Test
    @DisplayName("round-trips a public paste with no optional fields")
    void roundTripsMinimalPaste() {
        var paste = aPublicPaste().title(null).language(null).build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId())).contains(paste);
    }

    @Test
    @DisplayName("round-trips an unlisted paste with an expiry")
    void roundTripsExpiry() {
        var paste = anUnlistedPaste().expiresIn(Duration.ofDays(7)).build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId())).contains(paste);
    }

    @Test
    @DisplayName("round-trips a private paste with its password hash")
    void roundTripsPasswordHash() {
        var paste = aPrivatePaste().build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId())).contains(paste);
    }

    @Test
    @DisplayName("round-trips large, multi-line, non-ASCII content")
    void roundTripsLargeUnicodeContent() {
        var content = "héllo — 世界 🚀\n\ttabbed\r\n".repeat(20_000);
        var paste = aPublicPaste().content(content).build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId()))
                .hasValueSatisfying(found -> assertThat(found.getContent()).isEqualTo(content));
    }

    @Test
    @DisplayName("findById returns empty for an unknown id")
    void findByIdMissing() {
        repository.save(aPublicPaste().build());

        assertThat(repository.findById(PasteId.generate())).isEmpty();
    }

    @Test
    @DisplayName("findByName finds a saved paste")
    void findByName() {
        var paste = aPublicPaste().name("brave-otter").build();
        repository.save(aPublicPaste().name("calm-lynx").build());
        repository.save(paste);

        assertThat(repository.findByName("brave-otter")).contains(paste);
    }

    @Test
    @DisplayName("findByName returns empty for an unknown name")
    void findByNameMissing() {
        repository.save(aPublicPaste().name("brave-otter").build());

        assertThat(repository.findByName("sleepy-sloth")).isEmpty();
    }

    @Test
    @DisplayName("saving the same id twice fails")
    void rejectsDuplicateId() {
        var paste = aPublicPaste().build();
        repository.save(paste);

        assertThatThrownBy(() -> repository.save(paste)).isInstanceOf(DataAccessException.class);
    }
}
