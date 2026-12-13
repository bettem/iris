package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static com.github.bettem.iris.support.PasteFixtures.NOW;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ListPublicPastesUseCaseImpl")
class ListPublicPastesUseCaseImplTest {

    private final InMemoryPasteRepository repository = new InMemoryPasteRepository();
    private final ListPublicPastesUseCase useCase = new ListPublicPastesUseCaseImpl(repository);

    @Test
    @DisplayName("lists only public, unexpired pastes, newest first")
    void listsPublicPastes() {
        var older = aPublicPaste().name("older-owl").createdAt(NOW.minus(Duration.ofHours(2))).build();
        var newer = aPublicPaste().name("newer-newt").createdAt(NOW.minus(Duration.ofMinutes(5))).build();
        repository.with(older, newer, anUnlistedPaste().build(), aPrivatePaste().build(),
                aPublicPaste().expiredFor(Duration.ofMinutes(1)).build());

        assertThat(useCase.execute(null, 50))
                .extracting(summary -> summary.name().value())
                .containsExactly("newer-newt", "older-owl");
    }

    @Test
    @DisplayName("passes a trimmed query, and none for blank text")
    void trimsQuery() {
        repository.with(aPublicPaste().name("brave-otter").build(), aPublicPaste().name("calm-lynx")
                .files(new PasteFile(1, "retry.py", "python", "x")).build());

        assertThat(useCase.execute("  PYTHON ", 50)).extracting(s -> s.name().value()).containsExactly("calm-lynx");
        assertThat(useCase.execute("   ", 50)).hasSize(2);
    }

    @Test
    @DisplayName("applies the limit")
    void appliesLimit() {
        for (int i = 0; i < 5; i++) {
            repository.with(aPublicPaste().build());
        }

        assertThat(useCase.execute(null, 3)).hasSize(3);
    }

    @Test
    @DisplayName("sums the file sizes in bytes")
    void sumsSizes() {
        repository.with(aPublicPaste().files(new PasteFile(1, null, null, "héllo"), new PasteFile(2, null, null, "abc")).build());

        assertThat(useCase.execute(null, 50)).extracting(PasteSummary::size).containsExactly(9L);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 101})
    @DisplayName("rejects a limit outside 1 to 100")
    void rejectsBadLimit(int limit) {
        assertThatThrownBy(() -> useCase.execute(null, limit)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("rejects search text over 100 characters")
    void rejectsLongQuery() {
        assertThatThrownBy(() -> useCase.execute("x".repeat(101), 50)).isInstanceOf(BadRequestException.class);
    }
}
