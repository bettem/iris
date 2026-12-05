package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PasteExpiredException;
import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import com.github.bettem.iris.support.PasteFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Behaviour shared by every way of looking a paste up by id. {@link GetPasteUseCaseImplTest} runs it
 * once without a password (public paste) and once with the correct password (private paste).
 */
abstract class PasteLookupContract {

    protected InMemoryPasteRepository repository;

    @BeforeEach
    void setUpRepository() {
        repository = new InMemoryPasteRepository();
        createUseCase(repository);
    }

    /** Build the use case under test around the given repository. */
    protected abstract void createUseCase(InMemoryPasteRepository repository);

    /** A paste this use case returns successfully, given the credentials {@link #lookup} sends. */
    protected abstract PasteFixtures.Builder aReadablePaste();

    /** Look the paste up through the use case under test, with whatever credentials it needs. */
    protected abstract Paste lookup(PasteId id);

    @Test
    @DisplayName("returns a readable paste")
    void returnsReadablePaste() {
        var paste = aReadablePaste().build();
        repository.with(paste);

        assertThat(lookup(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("returns a paste that has not expired yet")
    void returnsPasteThatHasNotExpired() {
        var paste = aReadablePaste().expiresIn(Duration.ofHours(1)).build();
        repository.with(paste);

        assertThat(lookup(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("throws PasteNotFoundException for a null id")
    void throwsForNullId() {
        assertThatThrownBy(() -> lookup(null))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("throws PasteNotFoundException when no paste has the id")
    void throwsWhenMissing() {
        repository.with(aReadablePaste().build());

        assertThatThrownBy(() -> lookup(PasteId.generate()))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("throws PasteExpiredException for an expired paste")
    void throwsWhenExpired() {
        var paste = aReadablePaste().expiredFor(Duration.ofMinutes(5)).build();
        repository.with(paste);

        assertThatThrownBy(() -> lookup(paste.getId()))
                .isInstanceOf(PasteExpiredException.class);
    }

    @Test
    @DisplayName("never writes to the repository")
    void isReadOnly() {
        var paste = aReadablePaste().build();
        repository.with(paste);

        lookup(paste.getId());

        assertThat(repository.savedPastes()).isEmpty();
    }
}
