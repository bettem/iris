package com.github.bettem.iris.e2e;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * End-to-end: starts the packaged backend jar as a real process, then runs the packaged CLI against it,
 * exactly as a user would. Run by failsafe in the integration-test phase ({@code ./mvnw verify}).
 * <p>
 * The CLI under test is the native binary when {@code iris.cli.native} is set ({@code -Pcli-native}),
 * otherwise the slim CLI jar. Paths come from failsafe's systemPropertyVariables in pom.xml.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("CLI end-to-end: packaged CLI against the packaged backend")
class CliEndToEndIT {

    private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");

    private Path workDir;
    private Process server;
    private String serverUrl;

    record Cli(int exitCode, byte[] stdout, String stderr) {
        String out() {
            return new String(stdout, StandardCharsets.UTF_8);
        }
    }

    @BeforeAll
    void startServer() throws Exception {
        workDir = Files.createTempDirectory("iris-e2e");
        int port = freePort();
        serverUrl = "http://127.0.0.1:" + port;

        var builder = new ProcessBuilder(java(), "-jar", requiredFile("iris.server.jar").toString())
                .redirectErrorStream(true)
                .redirectOutput(workDir.resolve("server.log").toFile());
        var env = builder.environment();
        env.put("SERVER_PORT", String.valueOf(port));
        env.put("IRIS_DB_ENGINE", "h2");
        env.put("IRIS_DB_URL", "jdbc:h2:mem:iris-e2e;DB_CLOSE_DELAY=-1");
        env.put("IRIS_DATA_DIR", workDir.resolve("data").toString());
        server = builder.start();

        awaitServer(Duration.ofSeconds(120));
    }

    @AfterAll
    void stopServer() throws InterruptedException {
        if (server != null) {
            server.destroy();
            if (!server.waitFor(15, TimeUnit.SECONDS)) {
                server.destroyForcibly();
            }
        }
    }

    // ---------------------------------------------------------------- tests

    @Test
    @DisplayName("--version reports the build's version")
    void version() throws Exception {
        var run = cli("", "--version");

        assertThat(run.exitCode()).as(run.stderr()).isZero();
        assertThat(run.out().strip()).isEqualTo("iris " + System.getProperty("iris.version"));
    }

    @Test
    @DisplayName("a multi-line content argument round-trips exactly (server from IRIS_SERVER)")
    void multiLineArgument() throws Exception {
        var content = "# Notes\n\n- one\n\t- two (tab)\ntrailing spaces   \n";

        var id = created(cli("", "create", "--quiet", "--title", "Notes", content));

        assertThat(raw(id)).isEqualTo(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("content piped on stdin round-trips byte-for-byte")
    void stdinRoundTrip() throws Exception {
        var content = "def f():\r\n\treturn \"ünïcode — 世界 🚀\"\n\nno trailing newline";

        var id = created(cli(content, "create", "--quiet", "--language", "python"));

        assertThat(raw(id)).isEqualTo(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("get shows metadata and content")
    void getShowsPaste() throws Exception {
        var id = created(cli("", "create", "--quiet", "--title", "Greeting", "hello"));

        var run = cli("", "get", "--id", id);

        assertThat(run.exitCode()).as(run.stderr()).isZero();
        assertThat(run.out()).contains("title:      Greeting").contains("id:         " + id).contains("hello");
    }

    @Test
    @DisplayName("a private paste needs its password (exit 4 without it)")
    void privatePaste() throws Exception {
        var id = created(cli("", "create", "--quiet", "--password=hunter2", "--expires", "1h", "secret"));

        var withoutPassword = cli("", "get", "--id", id);
        var withPassword = cli("", "get", "--id", id, "--password=hunter2", "--raw");

        assertThat(withoutPassword.exitCode()).isEqualTo(4);
        assertThat(withoutPassword.stderr()).contains("401");
        assertThat(withPassword.exitCode()).as(withPassword.stderr()).isZero();
        assertThat(withPassword.out()).isEqualTo("secret");
    }

    @Test
    @DisplayName("an unknown paste exits 3")
    void notFound() throws Exception {
        var run = cli("", "get", "--id", "no-such-paste");

        assertThat(run.exitCode()).isEqualTo(3);
        assertThat(run.stderr()).contains("404");
    }

    @Test
    @DisplayName("an unreachable server exits 1")
    void unreachable() throws Exception {
        var run = cli("", "create", "--server", "http://127.0.0.1:1", "x");

        assertThat(run.exitCode()).isEqualTo(1);
        assertThat(run.stderr()).contains("Could not connect");
    }

    // ---------------------------------------------------------------- helpers

    private String created(Cli run) {
        assertThat(run.exitCode()).as("create failed: %s", run.stderr()).isZero();
        return run.out().strip();
    }

    private byte[] raw(String id) throws Exception {
        var run = cli("", "get", "--id", id, "--raw");
        assertThat(run.exitCode()).as(run.stderr()).isZero();
        return run.stdout();
    }

    private Cli cli(String stdin, String... args) throws Exception {
        var command = new ArrayList<String>(cliCommand());
        command.addAll(List.of(args));

        var out = Files.createTempFile(workDir, "cli", ".out");
        var err = Files.createTempFile(workDir, "cli", ".err");
        var builder = new ProcessBuilder(command)
                .redirectOutput(out.toFile())
                .redirectError(err.toFile());
        builder.environment().put("IRIS_SERVER", serverUrl);

        var process = builder.start();
        try (var in = process.getOutputStream()) {
            in.write(stdin.getBytes(StandardCharsets.UTF_8));
        }
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("CLI timed out: %s", command);
        }
        return new Cli(process.exitValue(), Files.readAllBytes(out), Files.readString(err, StandardCharsets.UTF_8));
    }

    private List<String> cliCommand() {
        var nativeBinary = System.getProperty("iris.cli.native", "");
        if (!nativeBinary.isBlank()) {
            return List.of(requiredFile("iris.cli.native").toString());
        }
        return List.of(java(), "-jar", requiredFile("iris.cli.jar").toString());
    }

    private void awaitServer(Duration timeout) throws Exception {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var probe = HttpRequest.newBuilder(URI.create(serverUrl + "/api/pastes/startup-probe"))
                .timeout(Duration.ofSeconds(5)).build();
        var deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (!server.isAlive()) {
                fail("Server exited with %d during startup:%n%s", server.exitValue(), serverLog());
            }
            try {
                http.send(probe, HttpResponse.BodyHandlers.discarding());
                return; // any HTTP response (404 here) means it is up
            } catch (IOException notYet) {
                Thread.sleep(500);
            }
        }
        fail("Server did not start within %s:%n%s", timeout, serverLog());
    }

    private String serverLog() throws IOException {
        var log = Files.readAllLines(workDir.resolve("server.log"));
        return String.join("\n", log.subList(Math.max(0, log.size() - 60), log.size()));
    }

    private static Path requiredFile(String property) {
        var value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("System property " + property + " is not set; run with ./mvnw verify");
        }
        var path = Path.of(value);
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("%s=%s does not exist; was it built?".formatted(property, path));
        }
        return path;
    }

    private static String java() {
        return Path.of(System.getProperty("java.home"), "bin", WINDOWS ? "java.exe" : "java").toString();
    }

    private static int freePort() throws IOException {
        try (var socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        }
    }
}
