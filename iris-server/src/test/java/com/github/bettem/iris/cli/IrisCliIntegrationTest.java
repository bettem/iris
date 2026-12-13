package com.github.bettem.iris.cli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the CLI against the real server (random port, in-memory H2), so every test goes through
 * actual HTTP calls to the controllers.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.database.engine=h2",
                "app.database.data-dir=target/test-data",
                "spring.datasource.url=jdbc:h2:mem:iris-cli-test;DB_CLOSE_DELAY=-1",
        })
@DisplayName("iris CLI against a running server")
class IrisCliIntegrationTest {

    @LocalServerPort
    int port;

    record Run(int exitCode, String out, String err) {
        /** The id printed by {@code create --quiet}. */
        String id() {
            return out.strip();
        }
    }

    private Run iris(String stdin, Terminal terminal, String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        var withServer = new ArrayList<String>();
        // --server is inherited, so it can go after the subcommand like any other option.
        var argList = List.of(args);
        if (!argList.isEmpty() && !argList.contains("--server") && !argList.getFirst().startsWith("-")) {
            withServer.add(argList.getFirst());
            withServer.add("--server=http://localhost:" + port);
            withServer.addAll(argList.subList(1, argList.size()));
        } else {
            withServer.addAll(argList);
        }
        var in = new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8));
        int code = IrisCli.run(withServer.toArray(String[]::new), in, terminal, out, err);
        return new Run(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    private Run iris(String... args) {
        return iris("", Terminal.none(), args);
    }

    private Run irisWithStdin(String stdin, String... args) {
        return iris(stdin, Terminal.none(), args);
    }

    private String raw(String id, String... extraArgs) {
        var args = new ArrayList<>(List.of("get", "--id", id, "--raw"));
        args.addAll(List.of(extraArgs));
        var run = iris(args.toArray(String[]::new));
        assertThat(run.exitCode()).as(run.err()).isZero();
        return run.out();
    }

    /** A terminal where the user types {@code password} at the prompt. */
    private static Terminal typing(String password) {
        return new Terminal() {
            @Override
            public boolean stdinIsTerminal() {
                return true;
            }

            @Override
            public Optional<char[]> readPassword(String prompt) {
                return Optional.of(password.toCharArray());
            }
        };
    }

    @Nested
    @DisplayName("create: content")
    class Content {

        @Test
        @DisplayName("keeps a quoted multi-line argument exactly")
        void multiLineArgument() {
            var content = "# Notes\n\n- one\n  - two\t(tab)\n\ntrailing spaces   \n";

            var run = iris("create", "-q", content);

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(raw(run.id())).isEqualTo(content);
        }

        @Test
        @DisplayName("joins unquoted words with single spaces")
        void joinsWords() {
            var run = iris("create", "-q", "hello", "brave", "new", "world");

            assertThat(raw(run.id())).isEqualTo("hello brave new world");
        }

        @Test
        @DisplayName("reads stdin byte-for-byte when no content is given")
        void readsStdin() {
            var content = "def f():\n\treturn \"ünïcode 🚀\"\r\nlast line without newline";

            var run = irisWithStdin(content, "create", "-q", "--language", "python");

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(raw(run.id())).isEqualTo(content);
        }

        @Test
        @DisplayName("reads stdin when the content is '-'")
        void dashReadsStdin() {
            var run = irisWithStdin("from stdin\n", "create", "-q", "-");

            assertThat(raw(run.id())).isEqualTo("from stdin\n");
        }

        @Test
        @DisplayName("reads --file")
        void readsFile(@TempDir Path dir) throws Exception {
            var file = dir.resolve("build.log");
            Files.writeString(file, "line 1\nline 2 ✓\n", StandardCharsets.UTF_8);

            var run = iris("create", "-q", "--file", file.toString());

            assertThat(raw(run.id())).isEqualTo("line 1\nline 2 ✓\n");
        }

        @Test
        @DisplayName("treats everything after the first content word as content, even option-like words and @names")
        void contentIsLast() {
            var run = iris("create", "-q", "echo", "--help", "-t", "x", "@alice", "--", "done");

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(raw(run.id())).isEqualTo("echo --help -t x @alice -- done");
        }

        @Test
        @DisplayName("content can start with a dash after --")
        void contentAfterDoubleDash() {
            var run = iris("create", "-q", "--", "-- SQL comment\nSELECT 1;");

            assertThat(raw(run.id())).isEqualTo("-- SQL comment\nSELECT 1;");
        }

        @Test
        @DisplayName("rejects empty content")
        void rejectsEmpty() {
            var run = irisWithStdin("", "create");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
            assertThat(run.err()).contains("content is empty");
        }

        @Test
        @DisplayName("repeated --file makes one file each, in order, titled with the file name")
        void severalFiles(@TempDir Path dir) throws Exception {
            var main = Files.writeString(dir.resolve("Main.java"), "class Main {}\n");
            var pom = Files.writeString(dir.resolve("pom.xml"), "<project/>");

            var run = iris("create", "-t", "Repro", "-l", "java", "-f", main.toString(), "--file", pom.toString());

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(run.out())
                    .contains("    1 Main.java  http://localhost:" + port + "/api/pastes/")
                    .contains("    2 pom.xml  ")
                    .contains("/files/2/raw");
            var id = run.out().lines().filter(l -> l.startsWith("  id:")).findFirst().orElseThrow().substring(11).strip();
            assertThat(raw(id, "--sequence", "1")).isEqualTo("class Main {}\n");
            assertThat(raw(id, "-n", "2")).isEqualTo("<project/>");
            assertThat(iris("get", "--id", id).out())
                    .contains("title:      Repro")
                    .contains("files:      2")
                    .contains("--- 1: Main.java (java)\nclass Main {}\n\n--- 2: pom.xml (java)\n<project/>\n");
        }

        @Test
        @DisplayName("rejects more than 20 --file before sending anything")
        void rejectsTooManyFiles(@TempDir Path dir) throws Exception {
            var args = new ArrayList<>(List.of("create"));
            for (int i = 0; i < 21; i++) {
                args.add("-f");
                args.add(Files.writeString(dir.resolve("f" + i + ".txt"), "x").toString());
            }

            var run = iris(args.toArray(String[]::new));

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
            assertThat(run.err()).contains("at most 20 files, got 21");
        }

        @Test
        @DisplayName("rejects an empty --file")
        void rejectsEmptyFile(@TempDir Path dir) throws Exception {
            var empty = Files.writeString(dir.resolve("empty.txt"), "");

            var run = iris("create", "--file", empty.toString());

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
            assertThat(run.err()).contains("empty.txt is empty");
        }

        @Test
        @DisplayName("rejects content given both as arguments and --file")
        void rejectsArgsAndFile(@TempDir Path dir) throws Exception {
            var file = Files.writeString(dir.resolve("a.txt"), "x");

            var run = iris("create", "--file", file.toString(), "also", "args");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }
    }

    @Nested
    @DisplayName("create: options and output")
    class CreateOptions {

        @Test
        @DisplayName("prints the name, id and URLs by default")
        void defaultOutput() {
            var run = iris("create", "--title", "Greeting", "hi");

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(run.out())
                    .startsWith("Created ")
                    .contains("(PUBLIC)")
                    .contains("url:     http://localhost:" + port + "/api/pastes/")
                    .contains("/raw");
        }

        @Test
        @DisplayName("--json prints the server's JSON")
        void json() {
            var run = iris("create", "--json", "hi");

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(run.out().strip()).startsWith("{").endsWith("}").contains("\"id\"");
        }

        @Test
        @DisplayName("sends title, language, visibility and expiry")
        void sendsOptions() {
            var id = iris("create", "-q", "-t", "My title", "-l", "java", "--visibility", "unlisted", "-e", "2h", "x").id();

            var shown = iris("get", "--id", id).out();

            assertThat(shown)
                    .contains("title:      My title")
                    .contains("--- 1 (java)")
                    .contains("visibility: UNLISTED")
                    .doesNotContain("expires:    never");
        }

        @Test
        @DisplayName("a password makes the paste PRIVATE")
        void passwordMeansPrivate() {
            var run = iris("create", "--password=hunter2", "secret");

            assertThat(run.out()).contains("(PRIVATE)");
        }

        @Test
        @DisplayName("-p prompts on the terminal")
        void promptsForPassword() {
            var id = iris("", typing("hunter2"), "create", "-q", "-p", "secret").id();

            assertThat(raw(id, "--password=hunter2")).isEqualTo("secret");
        }

        @Test
        @DisplayName("-p without a terminal fails instead of reading stdin")
        void promptNeedsTerminal() {
            var run = irisWithStdin("hunter2\n", "create", "-p", "secret");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
            assertThat(run.err()).contains("interactive terminal");
        }

        @Test
        @DisplayName("--visibility PRIVATE without a password is a usage error")
        void privateNeedsPassword() {
            var run = iris("create", "--visibility", "PRIVATE", "x");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }

        @Test
        @DisplayName("a password on a PUBLIC paste is a usage error")
        void publicWithPassword() {
            var run = iris("create", "--visibility", "PUBLIC", "--password=pw", "x");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "soon", "-5", "3y"})
        @DisplayName("rejects an invalid --expires")
        void invalidExpiry(String value) {
            var run = iris("create", "--expires", value, "x");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }

        @Test
        @DisplayName("--quiet and --json together is a usage error")
        void quietAndJson() {
            assertThat(iris("create", "-q", "--json", "x").exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }
    }

    @Nested
    @DisplayName("get")
    class Get {

        @Test
        @DisplayName("shows metadata then the content")
        void defaultOutput() {
            var id = iris("create", "-q", "-t", "Hello", "line 1\nline 2").id();

            var run = iris("get", "--id", id);

            assertThat(run.exitCode()).as(run.err()).isZero();
            assertThat(run.out())
                    .contains("title:      Hello")
                    .contains("visibility: PUBLIC")
                    .contains("expires:    never")
                    .contains("id:         " + id)
                    .contains("files:      1")
                    .endsWith("\n--- 1\nline 1\nline 2\n");
        }

        @Test
        @DisplayName("--raw adds nothing, not even a trailing newline")
        void rawAddsNothing() {
            var id = iris("create", "-q", "no newline").id();

            assertThat(raw(id)).isEqualTo("no newline");
        }

        @Test
        @DisplayName("--raw on a paste of several files needs --sequence")
        void rawNeedsSequence(@TempDir Path dir) throws Exception {
            var a = Files.writeString(dir.resolve("a.txt"), "a");
            var b = Files.writeString(dir.resolve("b.txt"), "b");
            var id = iris("create", "-q", "-f", a.toString(), "-f", b.toString()).id();

            var run = iris("get", "--id", id, "--raw");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
            assertThat(run.err()).contains("2 files").contains("--sequence (1, 2)");
        }

        @Test
        @DisplayName("--raw --sequence of a file the paste does not have exits 3")
        void rawUnknownSequence() {
            var id = iris("create", "-q", "x").id();

            var run = iris("get", "--id", id, "--raw", "--sequence", "9");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_NOT_FOUND);
        }

        @Test
        @DisplayName("--sequence without --raw is a usage error")
        void sequenceNeedsRaw() {
            assertThat(iris("get", "--id", "x", "--sequence", "1").exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }

        @Test
        @DisplayName("--json prints the server's JSON")
        void json() {
            var id = iris("create", "-q", "x").id();

            assertThat(iris("get", "--id", id, "--json").out()).contains("\"id\":\"" + id + "\"");
        }

        @Test
        @DisplayName("a private paste needs the password: exit 4 without it or with a wrong one")
        void privatePaste() {
            var id = iris("create", "-q", "--password=hunter2", "secret").id();

            var missing = iris("get", "--id", id);
            var wrong = iris("get", "--id", id, "--password=nope");

            assertThat(missing.exitCode()).isEqualTo(IrisCli.EXIT_PASSWORD);
            assertThat(missing.err()).contains("requires password").contains("401");
            assertThat(wrong.exitCode()).isEqualTo(IrisCli.EXIT_PASSWORD);
            assertThat(wrong.err()).contains("403");
            assertThat(raw(id, "--password=hunter2")).isEqualTo("secret");
            assertThat(iris("", typing("hunter2"), "get", "--id", id, "-p").out()).contains("secret");
        }

        @Test
        @DisplayName("an unknown id exits 3")
        void notFound() {
            var run = iris("get", "--id", "no-such-paste");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_NOT_FOUND);
            assertThat(run.err()).contains("404");
        }

        @Test
        @DisplayName("--id is required")
        void idRequired() {
            assertThat(iris("get").exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }
    }

    @Nested
    @DisplayName("--server")
    class Server {

        @Test
        @DisplayName("works before the subcommand too")
        void beforeSubcommand() {
            var run = iris("--server", "http://localhost:" + port + "/", "create", "-q", "x");

            assertThat(run.exitCode()).as(run.err()).isZero();
        }

        @Test
        @DisplayName("an unreachable server exits 1 with a hint")
        void unreachable() {
            var run = iris("create", "--server", "http://localhost:1", "x");

            assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_ERROR);
            assertThat(run.err()).contains("Could not connect").contains("IRIS_SERVER");
        }

        @ParameterizedTest
        @ValueSource(strings = {"localhost:8080", "ftp://example.com", "not a url"})
        @DisplayName("an invalid URL is a usage error")
        void invalid(String url) {
            assertThat(iris("create", "--server", url, "x").exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        }
    }

    @Test
    @DisplayName("no subcommand prints usage and exits 2")
    void noSubcommand() {
        var run = iris();

        assertThat(run.exitCode()).isEqualTo(IrisCli.EXIT_USAGE);
        assertThat(run.err()).contains("Usage: iris");
    }
}
