package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.bettem.iris.support.PasteFixtures.FIXED_CLOCK;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GetRawPasteUseCase")
class GetRawPasteServiceTest extends PasteLookupContract {

    private GetRawPasteUseCase useCase;

    @Override
    protected void createUseCase(InMemoryPasteRepository repository) {
        useCase = new GetRawPasteService(repository, FIXED_CLOCK);
    }

    @Override
    protected Paste lookup(PasteId id) {
        return useCase.execute(id);
    }

    @Test
    @DisplayName("returns the content untouched")
    void returnsContentVerbatim() {
        var content = "  line one\n\tline two  \r\n<script>&amp;</script>\n";
        var paste = aPublicPaste().content(content).build();
        repository.with(paste);

        assertThat(useCase.execute(paste.getId()).getContent()).isEqualTo(content);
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
