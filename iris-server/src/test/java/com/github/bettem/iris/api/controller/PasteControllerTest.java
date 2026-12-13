package com.github.bettem.iris.api.controller;

import com.github.bettem.iris.api.mapper.RequestMapper;
import com.github.bettem.iris.domain.exception.BadPasswordException;
import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.exception.PasteExpiredException;
import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.services.CreatePasteUseCase;
import com.github.bettem.iris.domain.services.GetPasteUseCase;
import com.github.bettem.iris.domain.services.ListPublicPastesUseCase;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.PasteFileSummary;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHasher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static com.github.bettem.iris.support.PasteFixtures.PASSWORD;
import static com.github.bettem.iris.support.PasteFixtures.aPrivatePaste;
import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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
    private ListPublicPastesUseCase listPublicPastes;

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
                    {"title":"Hello","files":[{"sequence":0,"content":"print(1)","language":"python"}],"visibility":"PUBLIC"}
                    """)
                    .andExpect(status().isCreated())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.name").isNotEmpty())
                    .andExpect(jsonPath("$.url").isNotEmpty())
                    .andExpect(jsonPath("$.createdAt").exists());

            var paste = capturedPaste();
            assertThat(paste.getTitle()).isEqualTo("Hello");
            assertThat(paste.getFiles()).containsExactly(new PasteFile(0, null, "python", "print(1)"));
            assertThat(paste.getVisibility()).isEqualTo(PasteVisibility.PUBLIC);
            assertThat(paste.getPasswordHash()).isNull();
            assertThat(paste.getExpiresAt()).isNull();
        }

        @Test
        @DisplayName("returns the id of the paste it created")
        void returnsIdOfCreatedPaste() throws Exception {
            var body = postJson(BASE, """
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"UNLISTED"}
                    """)
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            assertThat(body).contains(capturedPaste().getId().value());
        }

        @Test
        @DisplayName("hashes the password of a private paste and never stores it in plain text")
        void hashesPassword() throws Exception {
            postJson(BASE, """
                    {"files":[{"sequence":0,"content":"secret"}],"visibility":"PRIVATE","password":"%s"}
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
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"PUBLIC","expirationMinutes":30}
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
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"PUBLIC","expirationMinutes":-1}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @ParameterizedTest(name = "visibility = {0}")
        @ValueSource(strings = {"\"SECRET\"", "\"public\"", "\"\"", "null"})
        @DisplayName("returns 400 for an unknown visibility")
        void rejectsUnknownVisibility(String visibility) throws Exception {
            postJson(BASE, """
                    {"files":[{"sequence":0,"content":"x"}],"visibility":%s}
                    """.formatted(visibility))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 when visibility is missing")
        void rejectsMissingVisibility() throws Exception {
            postJson(BASE, """
                    {"files":[{"sequence":0,"content":"x"}]}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for a private paste without a password")
        void rejectsPrivateWithoutPassword() throws Exception {
            postJson(BASE, """
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"PRIVATE"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for a public paste with a password")
        void rejectsPublicWithPassword() throws Exception {
            postJson(BASE, """
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"PUBLIC","password":"pw"}
                    """)
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("creates a paste of several files, each with its own title and language, ordered by sequence")
        void createsMultiFilePaste() throws Exception {
            postJson(BASE, """
                    {"title":"Repro","visibility":"UNLISTED","files":[
                      {"sequence":2,"title":"pom.xml","language":"xml","content":"<project/>"},
                      {"sequence":1,"title":"Main.java","language":"java","content":"class Main {}"},
                      {"sequence":5,"content":"notes"}
                    ]}
                    """)
                    .andExpect(status().isCreated());

            var paste = capturedPaste();
            assertThat(paste.getTitle()).isEqualTo("Repro");
            assertThat(paste.getFiles()).containsExactly(
                    new PasteFile(1, "Main.java", "java", "class Main {}"),
                    new PasteFile(2, "pom.xml", "xml", "<project/>"),
                    new PasteFile(5, null, null, "notes"));
        }

        @ParameterizedTest(name = "files = {0}")
        @ValueSource(strings = {
                "null",
                "[]",
                "[{\"sequence\":0}]",
                "[{\"content\":\"x\"}]",
                "[{\"sequence\":-1,\"content\":\"x\"}]",
                "[{\"sequence\":1,\"content\":\"a\"},{\"sequence\":1,\"content\":\"b\"}]",
                "[null]",
        })
        @DisplayName("returns 400 for missing, empty or invalid files")
        void rejectsInvalidFiles(String files) throws Exception {
            postJson(BASE, """
                    {"visibility":"PUBLIC","files":%s}
                    """.formatted(files))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("accepts 20 files")
        void acceptsTwentyFiles() throws Exception {
            postJson(BASE, """
                    {"visibility":"PUBLIC","files":%s}
                    """.formatted(filesJson(20)))
                    .andExpect(status().isCreated());

            assertThat(capturedPaste().getFiles()).hasSize(20);
        }

        @Test
        @DisplayName("returns 400 for more than 20 files, before hashing the password")
        void rejectsTooManyFiles() throws Exception {
            postJson(BASE, """
                    {"visibility":"PRIVATE","password":"pw","files":%s}
                    """.formatted(filesJson(21)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("A paste can have at most 20 files, got 21"));

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("accepts a paste title and file title of 255 characters")
        void acceptsMaxLengthTitles() throws Exception {
            var title = "t".repeat(255);
            postJson(BASE, """
                    {"title":"%s","visibility":"PUBLIC","files":[{"sequence":0,"title":"%s","content":"x"}]}
                    """.formatted(title, title))
                    .andExpect(status().isCreated());

            assertThat(capturedPaste().getTitle()).hasSize(255);
            assertThat(capturedPaste().getFiles().getFirst().title()).hasSize(255);
        }

        @Test
        @DisplayName("accepts files without a title")
        void acceptsNullFileTitle() throws Exception {
            postJson(BASE, """
                    {"visibility":"PUBLIC","files":[{"sequence":0,"title":null,"content":"x"}]}
                    """)
                    .andExpect(status().isCreated());

            assertThat(capturedPaste().getFiles().getFirst().title()).isNull();
        }

        @Test
        @DisplayName("returns 400 for a paste title over 255 characters")
        void rejectsLongPasteTitle() throws Exception {
            postJson(BASE, """
                    {"title":"%s","visibility":"PUBLIC","files":[{"sequence":0,"content":"x"}]}
                    """.formatted("t".repeat(256)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Title must be at most 255 characters"));

            verifyNoInteractions(createPaste);
        }

        @Test
        @DisplayName("returns 400 for a file title over 255 characters")
        void rejectsLongFileTitle() throws Exception {
            postJson(BASE, """
                    {"visibility":"PUBLIC","files":[{"sequence":0,"content":"a"},{"sequence":1,"title":"%s","content":"b"}]}
                    """.formatted("t".repeat(256)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("File 1 title must be at most 255 characters"));

            verifyNoInteractions(createPaste);
        }

        private static String filesJson(int count) {
            return java.util.stream.IntStream.range(0, count)
                    .mapToObj(i -> "{\"sequence\":%d,\"content\":\"f%d\"}".formatted(i, i))
                    .collect(java.util.stream.Collectors.joining(",", "[", "]"));
        }

        @Test
        @DisplayName("returns 400 when files are missing")
        void rejectsMissingFiles() throws Exception {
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
                    {"files":[{"sequence":0,"content":"x"}],"visibility":"PUBLIC"}
                    """)
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /api/pastes")
    class ListPastes {

        @Test
        @DisplayName("returns summaries without content, passing the query and the default limit")
        void listsPastes() throws Exception {
            var summary = new PasteSummary(PasteId.generate(), new PasteName("brave-otter"), null,
                    List.of(new PasteFileSummary(1, "a.py", "python", 6), new PasteFileSummary(2, null, null, 3)),
                    Instant.parse("2026-12-12T10:00:00Z"), null);
            when(listPublicPastes.execute("py", ListPublicPastesUseCase.DEFAULT_LIMIT)).thenReturn(List.of(summary));

            mvc.perform(get(BASE).param("q", "py"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(summary.id().value()))
                    .andExpect(jsonPath("$[0].name").value("brave-otter"))
                    .andExpect(jsonPath("$[0].size").value(9))
                    .andExpect(jsonPath("$[0].files[0].title").value("a.py"))
                    .andExpect(jsonPath("$[0].files[0].language").value("python"))
                    .andExpect(jsonPath("$[0].files[0].size").value(6))
                    .andExpect(jsonPath("$[0].files[0].content").doesNotExist())
                    .andExpect(jsonPath("$[0].createdAt").exists())
                    .andExpect(jsonPath("$[0].expiresAt").doesNotExist());
        }

        @Test
        @DisplayName("passes the limit")
        void passesLimit() throws Exception {
            when(listPublicPastes.execute(null, 10)).thenReturn(List.of());

            mvc.perform(get(BASE).param("limit", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        @DisplayName("returns 400 when the use case rejects the request")
        void badRequest() throws Exception {
            when(listPublicPastes.execute(any(), org.mockito.ArgumentMatchers.anyInt())).thenThrow(new BadRequestException("bad limit"));

            mvc.perform(get(BASE).param("limit", "500")).andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 for a limit that is not a number")
        void nonNumericLimit() throws Exception {
            mvc.perform(get(BASE).param("limit", "lots")).andExpect(status().isBadRequest());

            verifyNoInteractions(listPublicPastes);
        }
    }

    @Nested
    @DisplayName("GET /api/pastes/{id}")
    class Get {

        @Test
        @DisplayName("returns the paste as JSON")
        void returnsPaste() throws Exception {
            var paste = aPublicPaste().title("Greeting").content("hi").language("text").expiresIn(Duration.ofHours(1)).build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(paste.getId().value()))
                    .andExpect(jsonPath("$.title").value("Greeting"))
                    .andExpect(jsonPath("$.files.length()").value(1))
                    .andExpect(jsonPath("$.files[0].sequence").value(0))
                    .andExpect(jsonPath("$.files[0].content").value("hi"))
                    .andExpect(jsonPath("$.files[0].language").value("text"))
                    .andExpect(jsonPath("$.content").doesNotExist())
                    .andExpect(jsonPath("$.visibility").value("PUBLIC"))
                    .andExpect(jsonPath("$.name").isString())
                    .andExpect(jsonPath("$.createdAt").exists())
                    .andExpect(jsonPath("$.updatedAt").exists())
                    .andExpect(jsonPath("$.expiresAt").exists());
        }

        @Test
        @DisplayName("returns every file in sequence order, with its title and language")
        void returnsFilesInOrder() throws Exception {
            var paste = aPublicPaste().files(
                    new PasteFile(7, null, null, "last"),
                    new PasteFile(1, "a.py", "python", "first")).build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.files.length()").value(2))
                    .andExpect(jsonPath("$.files[0].sequence").value(1))
                    .andExpect(jsonPath("$.files[0].title").value("a.py"))
                    .andExpect(jsonPath("$.files[0].language").value("python"))
                    .andExpect(jsonPath("$.files[0].content").value("first"))
                    .andExpect(jsonPath("$.files[1].sequence").value(7))
                    .andExpect(jsonPath("$.files[1].title").doesNotExist())
                    .andExpect(jsonPath("$.files[1].content").value("last"));
        }

        @Test
        @DisplayName("returns a private paste unlocked by the password header, without its hash")
        void returnsPrivatePaste() throws Exception {
            var paste = aPrivatePaste().content("the secret").build();
            when(getPaste.execute(paste.getId(), Optional.of(PASSWORD))).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}", paste.getId().value()).header(PasteController.PASSWORD_HEADER, PASSWORD))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.files[0].content").value("the secret"))
                    .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.password").doesNotExist());
        }
    }

    @Nested
    @DisplayName("GET /api/pastes/{id}/files/{sequence}/raw")
    class Raw {

        @Test
        @DisplayName("returns the file's content as plain text")
        void returnsRawContent() throws Exception {
            var paste = aPublicPaste().content("line 1\nline 2\n").build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/files/0/raw", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                    .andExpect(content().string("line 1\nline 2\n"));
        }

        @Test
        @DisplayName("returns non-ASCII content intact (UTF-8)")
        void returnsUtf8() throws Exception {
            var text = "héllo — 世界 🚀";
            var paste = aPublicPaste().content(text).build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            var bytes = mvc.perform(get(BASE + "/{id}/files/0/raw", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();

            assertThat(new String(bytes, StandardCharsets.UTF_8)).isEqualTo(text);
        }

        @Test
        @DisplayName("returns the file with the requested sequence")
        void returnsRequestedFile() throws Exception {
            var paste = aPublicPaste().files(
                    new PasteFile(1, null, null, "one"),
                    new PasteFile(3, null, null, "three")).build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/files/3/raw", paste.getId().value()))
                    .andExpect(status().isOk())
                    .andExpect(content().string("three"));
        }

        @Test
        @DisplayName("returns 404 when the paste has no file with that sequence")
        void unknownSequence() throws Exception {
            var paste = aPublicPaste().build();
            when(getPaste.execute(paste.getId(), Optional.empty())).thenReturn(paste);

            mvc.perform(get(BASE + "/{id}/files/9/raw", paste.getId().value()))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 400 for a sequence that is not a number")
        void nonNumericSequence() throws Exception {
            mvc.perform(get(BASE + "/{id}/files/first/raw", "abc"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(getPaste);
        }
    }

    /** The password header and error mapping behave the same on the JSON and raw endpoints. */
    @Nested
    @DisplayName("GET /api/pastes/{id} and /{id}/files/{sequence}/raw")
    class BothEndpoints {

        private static final String ID = "abc";

        static Stream<String> paths() {
            return Stream.of(BASE + "/{id}", BASE + "/{id}/files/0/raw");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("passes no password when the header is absent")
        void noHeader(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenReturn(aPublicPaste().build());

            mvc.perform(get(path, ID)).andExpect(status().isOk());

            verify(getPaste).execute(new PasteId(ID), Optional.empty());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("passes the password from the header")
        void passesHeader(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenReturn(aPrivatePaste().build());

            mvc.perform(get(path, ID).header(PasteController.PASSWORD_HEADER, PASSWORD))
                    .andExpect(status().isOk());

            verify(getPaste).execute(new PasteId(ID), Optional.of(PASSWORD));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("treats an empty header as no password")
        void emptyHeader(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenReturn(aPublicPaste().build());

            mvc.perform(get(path, ID).header(PasteController.PASSWORD_HEADER, ""))
                    .andExpect(status().isOk());

            verify(getPaste).execute(new PasteId(ID), Optional.empty());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("returns 404 when the paste is not found")
        void notFound(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenThrow(new PasteNotFoundException("nope"));

            mvc.perform(get(path, ID)).andExpect(status().isNotFound());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("returns 410 when the paste has expired")
        void expired(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenThrow(new PasteExpiredException("gone"));

            mvc.perform(get(path, ID)).andExpect(status().isGone());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("returns 401 when the paste needs a password")
        void passwordRequired(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenThrow(new PastePasswordRequiredException("locked"));

            mvc.perform(get(path, ID)).andExpect(status().isUnauthorized());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("paths")
        @DisplayName("returns 403 for a wrong password")
        void wrongPassword(String path) throws Exception {
            when(getPaste.execute(any(), any())).thenThrow(new BadPasswordException("wrong"));

            mvc.perform(get(path, ID).header(PasteController.PASSWORD_HEADER, "wrong"))
                    .andExpect(status().isForbidden());
        }
    }
}
