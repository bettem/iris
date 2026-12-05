package com.github.bettem.iris.api.controller;

import com.github.bettem.iris.api.mapper.RequestMapper;
import com.github.bettem.iris.domain.exception.BadPasswordException;
import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.services.CreatePasteUseCase;
import com.github.bettem.iris.domain.services.GetPasteUseCase;
import com.github.bettem.iris.domain.services.GetRawPasteUseCase;
import com.github.bettem.iris.domain.services.UnlockPasteUseCase;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHasher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static com.github.bettem.iris.support.PasteFixtures.PASSWORD;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for {@link PasteController}. The use cases are mocked; the real
 * {@link RequestMapper} and {@link PasswordHasher} are used so request mapping and
 * validation are covered through HTTP.
 */
@WebMvcTest(PasteController.class)
@Import({RequestMapper.class, PasswordHasher.class})
@DisplayName("PasteController")
class PasteControllerTest {

    private static final String BASE = "/api/pastes";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordHasher hasher;

    @MockitoBean
    private CreatePasteUseCase createPaste;
    @MockitoBean
    private GetPasteUseCase getPaste;
    @MockitoBean
    private GetRawPasteUseCase getRawPaste;
    @MockitoBean
    private UnlockPasteUseCase unlockPaste;

    private ResultActions postJson(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Paste capturedPaste() {
        var captor = ArgumentCaptor.forClass(Paste.class);
        verify(createPaste).execute(captor.capture());
        return captor.getValue();
    }

    @Nested
    @DisplayName("POST /api/pastes")
    class Create {

        @Test
        @DisplayName("creates a public paste and returns 201 with its id, name and url")
        void createsPublicPaste() throws Exception {
            postJson(BASE, """
                    {"title":"Hello","content":"print(1)","language":"python","visibility":"PUBLIC"}
                    """)
                    .andExpect(status().isCreated())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.name").isNotEmpty())
                    .andExpect(jsonPath("$.url").isNotEmpty())
                    .andExpect(jsonPath("$.createdAt").exists());

            var paste = capturedPaste();
            assertThat(paste.getTitle()).isEqualTo("Hello");
            assertThat(paste.getContent()).isEqualTo("print(1)");
            assertThat(paste.getLanguage()).isEqualTo("python");
            assertThat(paste.getVisibility()).isEqualTo(PasteVisibility.PUBLIC);
            assertThat(paste.getPasswordHash()).isNull();
            assertThat(paste.getExpiresAt()).isNull();
        }

        @Test
        @DisplayName("returns the id of the paste it created")
        void returnsIdOfCreatedPaste() throws Exception {
            var body = postJson(BASE, """
                    {"content":"x","visibility":"UNLISTED"}
                    """)
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            assertThat(body).contains(capturedPaste().getId().value());
        }

        @Test
        @DisplayName("hashes the password of a private paste and never stores it in plain text")
        void hashesPassword() throws Exception {
            postJson(BASE, """
                    {"content":"secret","visibility":"PRIVATE","password":"%s"}
                    """.formatted(PASSWORD))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.password").doesNotExist())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());

            var paste = capturedPaste();
            assertThat(paste.getPasswordHash()).isNotNull();
            assertThat(paste.getPasswordHash().value()).isNotEqualTo(PASSWORD);
            assertThat(hasher.matches(PASSWORD, paste.getPasswordHash())).isTrue();
        }

        @Test
        @DisplayName("sets the expiry from expirationMinutes")
        void setsExpiry() throws Exception {
            var before = Instant.now();

            postJson(BASE, """
                    {"content":"x","visibility":"PUBLIC","expirationMinutes":30}
                    """)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.expiresAt").exists());

            assertThat(capturedPaste().getExpiresAt())
                    .isCloseTo(before.plus(Duration.ofMinutes(30)), within(Duration.ofSeconds(5)));
        }

        @Test
        @DisplayName("returns 400 for a negative expirationMinutes")
        void rejectsNegativeExpiry() throws Exception {
            postJson(BASE, """
                    {"content":"x","visibility":"PUBLIC","expirationMinutes":-1}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @ParameterizedTest(name = "visibility = {0}")
        @ValueSource(strings = {"\"SECRET\"", "\"public\"", "\"\"", "null"})
        @DisplayName("returns 400 for an unknown visibility")
        void rejectsUnknownVisibility(String visibility) throws Exception {
            postJson(BASE, """
                    {"content":"x","visibility":%s}
                    """.formatted(visibility))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 when visibility is missing")
        void rejectsMissingVisibility() throws Exception {
            postJson(BASE, """
                    {"content":"x"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for a private paste without a password")
        void rejectsPrivateWithoutPassword() throws Exception {
            postJson(BASE, """
                    {"content":"x","visibility":"PRIVATE"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for a public paste with a password")
        void rejectsPublicWithPassword() throws Exception {
            postJson(BASE, """
                    {"content":"x","visibility":"PUBLIC","password":"pw"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 when content is missing")
        void rejectsMissingContent() throws Exception {
            postJson(BASE, """
                    {"title":"No body","visibility":"PUBLIC"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for malformed JSON")
        void rejectsMalformedJson() throws Exception {
            postJson(BASE, "{not json")
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 when the use case rejects the paste")
        void mapsBadRequestFromUseCase() throws Exception {
            doThrow(new BadRequestException("already expired")).when(createPaste).execute(any());

            postJson(BASE, """
                    {"content":"x","visibility":"PUBLIC"}
                    """)
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /api/pastes/{id}")
    class Get {

        @Test
        @DisplayName("returns the paste as JSON")
        void returnsPaste() throws Exception {
            var paste = aPublicPaste().title("Greeting").content("hi").language("text").expiresIn(Duration.ofHours(1)).build();
            when(getPaste.execute(paste.getId())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(paste.getId().value()))
                    .andExpect(jsonPath("$.title").value("Greeting"))
                    .andExpect(jsonPath("$.content").value("hi"))
                    .andExpect(jsonPath("$.language").value("text"))
                    .andExpect(jsonPath("$.visibility").value("PUBLIC"))
                    .andExpect(jsonPath("$.name").isString())
                    .andExpect(jsonPath("$.createdAt").exists())
                    .andExpect(jsonPath("$.updatedAt").exists())
                    .andExpect(jsonPath("$.expiresAt").exists());
        }

        @Test
        @DisplayName("passes the path id to the use case")
        void passesId() throws Exception {
            var paste = aPublicPaste().build();
            when(getPaste.execute(paste.getId())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value())).andExpect(status().isOk());

            verify(getPaste).execute(new PasteId(paste.getId().value()));
        }

        @Test
        @DisplayName("never exposes the password hash")
        void hidesPasswordHash() throws Exception {
            var paste = aPrivatePaste().build();
            when(getPaste.execute(paste.getId())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("returns 404 when the paste is not found")
        void notFound() throws Exception {
            when(getPaste.execute(any())).thenThrow(new PasteNotFoundException("nope"));

            mvc.perform(get(BASE + "/{id}", "missing"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 401 when the paste needs a password")
        void passwordRequired() throws Exception {
            when(getPaste.execute(any())).thenThrow(new PastePasswordRequiredException("locked"));

            mvc.perform(get(BASE + "/{id}", "locked"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /api/pastes/{id}/unlock")
    class Unlock {

        @Test
        @DisplayName("returns the paste when the use case unlocks it")
        void unlocks() throws Exception {
            var paste = aPrivatePaste().content("the secret").build();
            when(unlockPaste.execute(paste.getId(), PASSWORD)).thenReturn(paste);

            postJson(BASE + "/" + paste.getId().value() + "/unlock", """
                    {"password":"%s"}
                    """.formatted(PASSWORD))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(paste.getId().value()))
                    .andExpect(jsonPath("$.content").value("the secret"))
                    .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());

            verify(unlockPaste).execute(paste.getId(), PASSWORD);
        }

        @Test
        @DisplayName("passes a missing password through as null and returns 401")
        void missingPassword() throws Exception {
            when(unlockPaste.execute(any(), isNull())).thenThrow(new PastePasswordRequiredException("locked"));

            postJson(BASE + "/abc/unlock", "{}")
                    .andExpect(status().isUnauthorized());

            verify(unlockPaste).execute(new PasteId("abc"), null);
        }

        @Test
        @DisplayName("returns 403 for a wrong password")
        void wrongPassword() throws Exception {
            when(unlockPaste.execute(any(), anyString())).thenThrow(new BadPasswordException("wrong"));

            postJson(BASE + "/abc/unlock", """
                    {"password":"wrong"}
                    """)
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("returns 404 when the paste is not found")
        void notFound() throws Exception {
            when(unlockPaste.execute(any(), any())).thenThrow(new PasteNotFoundException("nope"));

            postJson(BASE + "/missing/unlock", """
                    {"password":"pw"}
                    """)
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 400 when there is no body")
        void noBody() throws Exception {
            mvc.perform(post(BASE + "/abc/unlock").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest());

            verify(unlockPaste, never()).execute(any(), any());
        }
    }

    @Nested
    @DisplayName("GET /api/pastes/{id}/raw")
    class Raw {

        @Test
        @DisplayName("returns a public paste's content as plain text with no request body")
        void returnsRawContentWithoutBody() throws Exception {
            var paste = aPublicPaste().content("line 1\nline 2\n").build();
            when(getRawPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/raw", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                    .andExpect(content().string("line 1\nline 2\n"));

            verify(getRawPaste).execute(paste.getId(), Optional.empty());
            verifyNoInteractions(getPaste);
        }

        @Test
        @DisplayName("passes a supplied password to the use case")
        void passesPassword() throws Exception {
            var paste = aPrivatePaste().content("secret").build();
            when(getRawPaste.execute(paste.getId(), Optional.of(PASSWORD))).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/raw", paste.getId().value())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"password":"%s"}
                                    """.formatted(PASSWORD)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("secret"));

            verify(getRawPaste).execute(paste.getId(), Optional.of(PASSWORD));
        }

        @Test
        @DisplayName("treats a body without a password as Optional.empty(), never null")
        void bodyWithoutPassword() throws Exception {
            var paste = aPublicPaste().build();
            when(getRawPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/raw", paste.getId().value())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isOk());

            verify(getRawPaste).execute(paste.getId(), Optional.empty());
        }

        @Test
        @DisplayName("returns non-ASCII content intact (UTF-8)")
        void returnsUtf8() throws Exception {
            var text = "héllo — 世界 🚀";
            var paste = aPublicPaste().content(text).build();
            when(getRawPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            var bytes = mvc.perform(get(BASE + "/{id}/raw", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();

            assertThat(new String(bytes, StandardCharsets.UTF_8)).isEqualTo(text);
        }

        @Test
        @DisplayName("returns 404 when the paste is not found")
        void notFound() throws Exception {
            when(getRawPaste.execute(any(), any())).thenThrow(new PasteNotFoundException("nope"));

            mvc.perform(get(BASE + "/{id}/raw", "missing"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 401 when the paste needs a password")
        void passwordRequired() throws Exception {
            when(getRawPaste.execute(any(), any())).thenThrow(new PastePasswordRequiredException("locked"));

            mvc.perform(get(BASE + "/{id}/raw", "locked"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("returns 403 for a wrong password")
        void wrongPassword() throws Exception {
            when(getRawPaste.execute(any(), any())).thenThrow(new BadPasswordException("wrong"));

            mvc.perform(get(BASE + "/{id}/raw", "locked")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"password":"wrong"}
                                    """))
                    .andExpect(status().isForbidden());
        }
    }
}
