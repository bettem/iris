package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Behaviour shared by every use case that looks a paste up by id
 * ({@link GetPasteUseCase}, {@link GetRawPasteUseCase}, {@link UnlockPasteUseCase}).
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

    /** Look the paste up through the use case under test. */
    protected abstract Paste lookup(PasteId id);

    @Test
    @DisplayName("returns a public paste")
    void returnsPublicPaste() {
        var paste = aPublicPaste().build();
        repository.with(paste);

        assertThat(lookup(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("returns an unlisted paste")
    void returnsUnlistedPaste() {
        var paste = anUnlistedPaste().build();
        repository.with(paste);

        assertThat(lookup(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("returns a paste that has not expired yet")
    void returnsPasteThatHasNotExpired() {
        var paste = aPublicPaste().expiresIn(Duration.ofMinutes(1)).build();
        repository.with(paste);

        assertThat(lookup(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("throws PasteNotFoundException when no paste has the id")
    void throwsWhenMissing() {
        repository.with(aPublicPaste().build());

        assertThatThrownBy(() -> lookup(PasteId.generate()))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("throws PasteNotFoundException for an expired paste")
    void throwsWhenExpired() {
        var paste = aPublicPaste().expiredFor(Duration.ofMinutes(1)).build();
        repository.with(paste);

        assertThatThrownBy(() -> lookup(paste.getId()))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("treats a paste expiring exactly now as expired")
    void throwsWhenExpiringExactlyNow() {
        var paste = aPublicPaste().expiringNow().build();
        repository.with(paste);

        assertThatThrownBy(() -> lookup(paste.getId()))
                .isInstanceOf(PasteNotFoundException.class);
    }

    @Test
    @DisplayName("never writes to the repository")
    void isReadOnly() {
        var paste = aPublicPaste().build();
        repository.with(paste);

        lookup(paste.getId());

        assertThat(repository.savedPastes()).isEmpty();
    }
}
