package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import com.github.bettem.iris.support.PasteFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GetPasteUseCaseImpl")
class GetPasteUseCaseImplTest extends PasteLookupContract {

    private GetPasteUseCase useCase;

    @Override
    protected void createUseCase(InMemoryPasteRepository repository) {
        useCase = new GetPasteUseCaseImpl(repository);
    }

    @Override
    protected PasteFixtures.Builder aReadablePaste() {
        return aPublicPaste();
    }

    @Override
    protected Paste lookup(PasteId id) {
        return useCase.execute(id);
    }

    @Test
    @DisplayName("returns an unlisted paste")
    void returnsUnlistedPaste() {
        var paste = anUnlistedPaste().build();
        repository.with(paste);

        assertThat(useCase.execute(paste.getId())).isEqualTo(paste);
    }

    @Test
    @DisplayName("throws PastePasswordRequiredException for a private paste")
    void privatePasteRequiresPassword() {
        var paste = aPrivatePaste().build();
        repository.with(paste);

        assertThatThrownBy(() -> useCase.execute(paste.getId()))
                .isInstanceOf(PastePasswordRequiredException.class);
    }
}
