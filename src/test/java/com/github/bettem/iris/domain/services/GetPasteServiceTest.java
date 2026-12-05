package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.bettem.iris.support.PasteFixtures.FIXED_CLOCK;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GetPasteUseCase")
class GetPasteServiceTest extends PasteLookupContract {

    private GetPasteUseCase useCase;

    @Override
    protected void createUseCase(InMemoryPasteRepository repository) {
        useCase = new GetPasteService(repository, FIXED_CLOCK);
    }

    @Override
    protected Paste lookup(PasteId id) {
        return useCase.execute(id);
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
