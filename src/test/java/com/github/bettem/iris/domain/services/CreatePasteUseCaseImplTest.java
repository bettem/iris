package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CreatePasteUseCaseImpl")
class CreatePasteUseCaseImplTest {

    private InMemoryPasteRepository repository;
    private CreatePasteUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPasteRepository();
        useCase = new CreatePasteUseCaseImpl(repository);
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
    @DisplayName("saves a paste with an expiry")
    void savesPasteWithExpiry() {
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
}
