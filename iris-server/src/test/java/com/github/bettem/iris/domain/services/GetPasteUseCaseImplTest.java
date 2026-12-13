package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadPasswordException;
import com.github.bettem.iris.domain.exception.PasteExpiredException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.support.InMemoryPasteRepository;
import com.github.bettem.iris.support.PasteFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Optional;

import static com.github.bettem.iris.support.PasteFixtures.PASSWORD;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static com.github.bettem.iris.support.PasteFixtures.anUnlistedPaste;
import static com.github.bettem.iris.support.PasteFixtures.hasher;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GetPasteUseCaseImpl")
class GetPasteUseCaseImplTest {

    /** Lookup behaviour for a public paste fetched without a password. */
    @Nested
    @DisplayName("without a password")
    class WithoutPassword extends PasteLookupContract {

        private GetPasteUseCase useCase;

        @Override
        protected void createUseCase(InMemoryPasteRepository repository) {
            useCase = new GetPasteUseCaseImpl(repository, hasher());
        }

        @Override
        protected PasteFixtures.Builder aReadablePaste() {
            return aPublicPaste();
        }

        @Override
        protected Paste lookup(PasteId id) {
            return useCase.execute(id, Optional.empty());
        }

        @Test
        @DisplayName("returns an unlisted paste")
        void returnsUnlistedPaste() {
            var paste = anUnlistedPaste().build();
            repository.with(paste);

            assertThat(useCase.execute(paste.getId(), Optional.empty())).isEqualTo(paste);
        }

        @Test
        @DisplayName("returns the content untouched")
        void returnsContentVerbatim() {
            var content = "  line one\n\tline two  \r\n<script>&amp;</script>\n";
            var paste = aPublicPaste().content(content).build();
            repository.with(paste);

            assertThat(useCase.execute(paste.getId(), Optional.empty()).getFiles().getFirst().content()).isEqualTo(content);
        }

        @Test
        @DisplayName("throws PastePasswordRequiredException for a private paste")
        void privatePasteRequiresPassword() {
            var paste = aPrivatePaste().build();
            repository.with(paste);

            assertThatThrownBy(() -> useCase.execute(paste.getId(), Optional.empty()))
                    .isInstanceOf(PastePasswordRequiredException.class);
        }
    }

    /** Lookup behaviour for a private paste fetched with the correct password. */
    @Nested
    @DisplayName("with a password")
    class WithPassword extends PasteLookupContract {

        private GetPasteUseCase useCase;

        @Override
        protected void createUseCase(InMemoryPasteRepository repository) {
            useCase = new GetPasteUseCaseImpl(repository, hasher());
        }

        @Override
        protected PasteFixtures.Builder aReadablePaste() {
            return aPrivatePaste();
        }

        @Override
        protected Paste lookup(PasteId id) {
            return useCase.execute(id, Optional.of(PASSWORD));
        }

        @ParameterizedTest(name = "password = [{0}]")
        @ValueSource(strings = {"not the password", "   "})
        @DisplayName("throws BadPasswordException for a wrong password")
        void rejectsWrongPassword(String password) {
            var paste = aPrivatePaste().build();
            repository.with(paste);

            assertThatThrownBy(() -> useCase.execute(paste.getId(), Optional.of(password)))
                    .isInstanceOf(BadPasswordException.class);
        }

        @Test
        @DisplayName("password check is case-sensitive")
        void passwordIsCaseSensitive() {
            var paste = aPrivatePaste().build();
            repository.with(paste);

            assertThatThrownBy(() -> useCase.execute(paste.getId(), Optional.of(PASSWORD.toUpperCase())))
                    .isInstanceOf(BadPasswordException.class);
        }

        @Test
        @DisplayName("throws BadPasswordException for an empty password")
        void rejectsEmptyPassword() {
            var paste = aPrivatePaste().build();
            repository.with(paste);

            assertThatThrownBy(() -> useCase.execute(paste.getId(), Optional.of("")))
                    .isInstanceOf(BadPasswordException.class);
        }

        @Test
        @DisplayName("ignores a password sent for a public paste")
        void ignoresPasswordForPublicPaste() {
            var paste = aPublicPaste().build();
            repository.with(paste);

            assertThat(useCase.execute(paste.getId(), Optional.of("anything"))).isEqualTo(paste);
        }

        @Test
        @DisplayName("an expired private paste throws PasteExpiredException, even with the correct password")
        void expiredPrivatePasteIsNotFound() {
            var paste = aPrivatePaste().expiredFor(Duration.ofMinutes(5)).build();
            repository.with(paste);

            assertThatThrownBy(() -> useCase.execute(paste.getId(), Optional.of(PASSWORD)))
                    .isInstanceOf(PasteExpiredException.class);
        }
    }
}
