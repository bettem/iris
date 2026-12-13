package com.github.bettem.iris.infra.repository;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.model.PasteFileSummary;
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
import java.time.Instant;

import static com.github.bettem.iris.support.PasteFixtures.NOW;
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
        var paste = aPublicPaste().title(null).files(new PasteFile(0, null, null, "x")).build();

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
                .hasValueSatisfying(found -> assertThat(found.getFiles().getFirst().content()).isEqualTo(content));
    }

    @Test
    @DisplayName("round-trips several files in sequence order, with their titles and languages")
    void roundTripsFiles() {
        var paste = aPublicPaste().files(
                new PasteFile(10, null, null, "last"),
                new PasteFile(0, "Main.java", "java", "class Main {}"),
                new PasteFile(3, "notes.md", null, "# Notes\n")).build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId())).contains(paste);
        assertThat(repository.findById(paste.getId()).orElseThrow().getFiles())
                .extracting(PasteFile::sequence)
                .containsExactly(0, 3, 10);
    }

    @Test
    @DisplayName("round-trips a paste with the maximum of 20 files")
    void roundTripsMaxFiles() {
        var files = java.util.stream.IntStream.range(0, Paste.MAX_FILES)
                .mapToObj(i -> new PasteFile(i, "f" + i, null, "content " + i))
                .toArray(PasteFile[]::new);
        var paste = aPublicPaste().files(files).build();

        repository.save(paste);

        assertThat(repository.findById(paste.getId())).contains(paste);
    }

    @Test
    @DisplayName("keeps each paste's files separate")
    void filesBelongToTheirPaste() {
        var first = aPublicPaste().content("first").build();
        var second = aPublicPaste().files(new PasteFile(0, null, null, "second a"), new PasteFile(1, null, null, "second b")).build();

        repository.save(first);
        repository.save(second);

        assertThat(repository.findById(first.getId())).contains(first);
        assertThat(repository.findByName(second.getName().value())).contains(second);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM paste_files", Integer.class)).isEqualTo(3);
    }

    @Test
    @DisplayName("deleting a paste deletes its files")
    void deletesFilesWithPaste() {
        var paste = aPublicPaste().files(new PasteFile(0, null, null, "a"), new PasteFile(1, null, null, "b")).build();
        repository.save(paste);

        jdbc.update("DELETE FROM pastes WHERE id = ?", paste.getId().value());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM paste_files", Integer.class)).isZero();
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
    @DisplayName("findPublic lists only public, unexpired pastes, newest first, with file summaries")
    void findPublicFiltersAndOrders() {
        var older = aPublicPaste().name("older-owl").createdAt(NOW.minus(Duration.ofHours(2))).build();
        var newer = aPublicPaste().name("newer-newt").createdAt(NOW.minus(Duration.ofMinutes(5)))
                .files(new PasteFile(2, "b.md", "markdown", "abc"), new PasteFile(1, "a.py", "python", "héllo")).build();
        repository.save(older);
        repository.save(newer);
        repository.save(anUnlistedPaste().build());
        repository.save(aPrivatePaste().build());
        repository.save(aPublicPaste().expiredFor(Duration.ofMinutes(1)).build());

        var found = repository.findPublic(null, Instant.now(), 50);

        assertThat(found).extracting(summary -> summary.name().value()).containsExactly("newer-newt", "older-owl");
        assertThat(found.getFirst().files()).containsExactly(
                new PasteFileSummary(1, "a.py", "python", 6),
                new PasteFileSummary(2, "b.md", "markdown", 3));
        assertThat(found.getFirst().size()).isEqualTo(9);
        assertThat(found.getFirst().createdAt()).isEqualTo(newer.getCreatedAt());
    }

    @Test
    @DisplayName("findPublic searches name, file title and language, ignoring case")
    void findPublicSearches() {
        repository.save(aPublicPaste().name("brave-otter").files(new PasteFile(1, "Retry.PY", null, "x")).build());
        repository.save(aPublicPaste().name("calm-lynx").files(new PasteFile(1, null, "sql", "x")).build());
        repository.save(aPublicPaste().name("quiet-heron").files(new PasteFile(1, null, null, "otter in content")).build());

        var now = Instant.now();
        assertThat(repository.findPublic("OTTER", now, 50)).extracting(s -> s.name().value()).containsExactly("brave-otter");
        assertThat(repository.findPublic("retry", now, 50)).extracting(s -> s.name().value()).containsExactly("brave-otter");
        assertThat(repository.findPublic("SQL", now, 50)).extracting(s -> s.name().value()).containsExactly("calm-lynx");
        assertThat(repository.findPublic("nothing", now, 50)).isEmpty();
    }

    @Test
    @DisplayName("findPublic treats % and _ in the search as plain characters")
    void findPublicEscapesWildcards() {
        repository.save(aPublicPaste().name("brave-otter").files(new PasteFile(1, "100%_done.txt", null, "x")).build());
        repository.save(aPublicPaste().name("calm-lynx").files(new PasteFile(1, "1000 done.txt", null, "x")).build());

        assertThat(repository.findPublic("0%_", Instant.now(), 50)).extracting(s -> s.name().value()).containsExactly("brave-otter");
        assertThat(repository.findPublic("_", Instant.now(), 50)).extracting(s -> s.name().value()).containsExactly("brave-otter");
    }

    @Test
    @DisplayName("findPublic applies the limit")
    void findPublicLimit() {
        for (int i = 0; i < 5; i++) {
            repository.save(aPublicPaste().build());
        }

        assertThat(repository.findPublic(null, Instant.now(), 3)).hasSize(3);
    }

    @Test
    @DisplayName("saving the same id twice fails")
    void rejectsDuplicateId() {
        var paste = aPublicPaste().build();
        repository.save(paste);

        assertThatThrownBy(() -> repository.save(paste)).isInstanceOf(DataAccessException.class);
    }
}
