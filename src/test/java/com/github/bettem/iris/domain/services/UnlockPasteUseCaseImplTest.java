package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadPasswordException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import com.github.bettem.iris.support.PasteFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.bettem.iris.support.PasteFixtures.PASSWORD;
import static com.github.bettem.iris.support.PasteFixtures.aPaste;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.hasher;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the shared lookup contract against a private paste with the correct password,
 * then covers password handling.
 */
@DisplayName("UnlockPasteUseCaseImpl")
class UnlockPasteUseCaseImplTest extends PasteLookupContract {

    private UnlockPasteUseCase useCase;

    @Override
    protected void createUseCase(InMemoryPasteRepository repository) {
        useCase = new UnlockPasteUseCaseImpl(repository, hasher());
    }

    @Override
    protected PasteFixtures.Builder aReadablePaste() {
        return aPrivatePaste();
    }

    @Override
    protected Paste lookup(PasteId id) {
        return useCase.execute(id, PASSWORD);
    }

    @Test
    @DisplayName("throws PastePasswordRequiredException when no password is given")
    void rejectsNullPassword() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), null))
                .isInstanceOf(PastePasswordRequiredException.class);
    }

    @ParameterizedTest(name = "password = [{0}]")
    @ValueSource(strings = {"not the password", "", "   "})
    @DisplayName("throws BadPasswordException for a wrong password")
    void rejectsWrongPassword(String password) {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), password))
                .isInstanceOf(BadPasswordException.class);
    }

    @Test
    @DisplayName("password check is case-sensitive")
    void passwordIsCaseSensitive() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), PASSWORD.toUpperCase()))
                .isInstanceOf(BadPasswordException.class);
    }

    @ParameterizedTest
    @EnumSource(names = {"PUBLIC", "UNLISTED"})
    @DisplayName("refuses to unlock a paste that has no password")
    void refusesPasteWithoutPassword(PasteVisibility visibility) {
        var paste = aPaste().visibility(visibility).build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId(), "anything"))
                .isInstanceOf(PastePasswordRequiredException.class);
    }
}
