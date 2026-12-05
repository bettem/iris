package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.FIXED_CLOCK;
import static com.github.bettem.iris.support.PasteFixtures.PASSWORD;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.hasher;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the shared lookup contract with the correct password, then covers password handling.
 */
@DisplayName("UnlockPasteUseCase")
class UnlockPasteServiceTest extends PasteLookupContract {

    private UnlockPasteUseCase useCase;

    @Override
    protected void createUseCase(InMemoryPasteRepository repository) {
        useCase = new UnlockPasteService(repository, hasher(), FIXED_CLOCK);
    }

    @Override
    protected Paste lookup(PasteId id) {
        return useCase.execute(id, PASSWORD);
    }

    @Test
    @DisplayName("returns a private paste when the password is correct")
    void unlocksWithCorrectPassword() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThat(useCase.execute(paste.getId(), PASSWORD)).isEqualTo(paste);
    }

    @Test
    @DisplayName("rejects a wrong password for a private paste")
    void rejectsWrongPassword() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), "not the password"))
                .isInstanceOf(PastePasswordRequiredException.class);
    }

    @Test
    @DisplayName("password check is case-sensitive")
    void passwordIsCaseSensitive() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), PASSWORD.toUpperCase()))
                .isInstanceOf(PastePasswordRequiredException.class);
    }

    @ParameterizedTest(name = "password = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("rejects a missing or blank password for a private paste")
    void rejectsMissingPassword(String password) {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), password))
                .isInstanceOf(PastePasswordRequiredException.class);
    }

    @ParameterizedTest(name = "password = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"anything"})
    @DisplayName("returns a non-private paste whatever password is given")
    void ignoresPasswordForNonPrivatePaste(String password) {
        var paste = aPublicPaste().build();
        repository.with(paste);

        assertThat(useCase.execute(paste.getId(), password)).isEqualTo(paste);
    }

    @Test
    @DisplayName("an expired private paste is not found, even with the correct password")
    void expiredPrivatePasteIsNotFound() {
        var paste = aPrivatePaste().expiredFor(Duration.ofSeconds(1)).build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), PASSWORD))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("a missing paste is not found, whatever password is given")
    void missingPasteIsNotFoundWithoutPassword() {
        assertThatThrownBy(() -> useCase.execute(PasteId.generate(), null))
                .isInstanceOf(PasteNotFoundException.class);
    }
}
