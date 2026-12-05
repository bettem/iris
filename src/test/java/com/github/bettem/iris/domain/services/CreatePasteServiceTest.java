package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.FIXED_CLOCK;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CreatePasteUseCase")
class CreatePasteServiceTest {

    private InMemoryPasteRepository repository;
    private CreatePasteUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPasteRepository();
        useCase = new CreatePasteService(repository, FIXED_CLOCK);
    }

    @Test
    @DisplayName("saves a public paste")
    void savesPublicPaste() {
        var paste = aPublicPaste().build();

        useCase.execute(paste);

        assertThat(repository.savedPastes()).containsExactly(paste);
        assertThat(repository.findById(paste.getId())).contains(paste);
    }

    @Test
    @DisplayName("saves an unlisted paste")
    void savesUnlistedPaste() {
        var paste = anUnlistedPaste().build();

        useCase.execute(paste);

        assertThat(repository.savedPastes()).containsExactly(paste);
    }

    @Test
    @DisplayName("saves a private paste with its password hash")
    void savesPrivatePaste() {
        var paste = aPrivatePaste().build();

        useCase.execute(paste);

        assertThat(repository.savedPastes()).singleElement()
                .satisfies(saved -> assertThat(saved.getPasswordHash()).isEqualTo(paste.getPasswordHash()));
    }

    @Test
    @DisplayName("saves a paste with a future expiry")
    void savesPasteWithFutureExpiry() {
        var paste = aPublicPaste().expiresIn(Duration.ofMinutes(10)).build();

        useCase.execute(paste);

        assertThat(repository.savedPastes()).containsExactly(paste);
    }

    @Test
    @DisplayName("saves each paste exactly once")
    void savesOnce() {
        var first = aPublicPaste().build();
        var second = aPublicPaste().build();

        useCase.execute(first);
        useCase.execute(second);

        assertThat(repository.savedPastes()).containsExactly(first, second);
    }

    @Test
    @DisplayName("rejects a null paste")
    void rejectsNull() {
        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(NullPointerException.class);
        assertThat(repository.savedPastes()).isEmpty();
    }

    @Test
    @DisplayName("rejects a paste that has already expired")
    void rejectsAlreadyExpiredPaste() {
        var paste = aPublicPaste().expiredFor(Duration.ofMinutes(1)).build();

        assertThatThrownBy(() -> useCase.execute(paste))
                .isInstanceOf(BadRequestException.class);
        assertThat(repository.savedPastes()).isEmpty();
    }
}
