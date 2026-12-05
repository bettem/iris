package com.github.bettem.iris.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.ScopeType;
import picocli.CommandLine.Spec;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;

/**
 * Command-line client for the Iris REST API. Runs without starting Spring.
 *
 * <pre>
 * iris create --title "Notes" --language md "some content"
 * cat file.py | iris create --language python
 * iris get --id &lt;id&gt; --raw
 * </pre>
 *
 * Build with {@code ./mvnw package} and run {@code bin/iris} or {@code java -jar target/iris-*-cli.jar};
 * {@code ./mvnw -Pcli-native package} builds a native binary at {@code target/iris} (needs GraalVM 25).
 */
@Command(
        name = "iris",
        mixinStandardHelpOptions = true,
        versionProvider = IrisCli.VersionProvider.class,
        description = "Command-line client for the Iris paste service.",
        subcommands = {CreateCommand.class, GetCommand.class, CommandLine.HelpCommand.class},
        footerHeading = "%nExit codes:%n",
        footer = {
                "  0  Success",
                "  1  Error (server unreachable, unexpected response, ...)",
                "  2  Invalid usage",
                "  3  Paste not found or expired",
                "  4  Password required or wrong",
                "",
                "Environment:",
                "  IRIS_SERVER  Default for --server",
        })
public class IrisCli implements Callable<Integer> {

    public static final int EXIT_OK = 0;
    public static final int EXIT_ERROR = 1;
    public static final int EXIT_USAGE = 2;
    public static final int EXIT_NOT_FOUND = 3;
    public static final int EXIT_PASSWORD = 4;

    @Option(names = {"-s", "--server"},
            scope = ScopeType.INHERIT,
            paramLabel = "URL",
            defaultValue = "${env:IRIS_SERVER:-http://localhost:8080}",
            description = "Iris server URL. Defaults to $IRIS_SERVER, else http://localhost:8080 (now: ${DEFAULT-VALUE}).")
    String server;

    @Spec
    CommandSpec spec;

    private final InputStream stdin;
    private final Terminal terminal;

    public IrisCli(InputStream stdin, Terminal terminal) {
        this.stdin = stdin;
        this.terminal = terminal;
    }

    /** Running {@code iris} with no command prints usage. */
    @Override
    public Integer call() {
        spec.commandLine().usage(spec.commandLine().getErr());
        return EXIT_USAGE;
    }

    IrisClient client() {
        try {
            return new IrisClient(server);
        } catch (IllegalArgumentException e) {
            throw new ParameterException(spec.commandLine(), e.getMessage());
        }
    }

    InputStream stdin() {
        return stdin;
    }

    Terminal terminal() {
        return terminal;
    }

    /** Builds a fully configured command line. Separate from {@link #main} so tests can drive it. */
    public static CommandLine commandLine(InputStream stdin, Terminal terminal, OutputStream out, OutputStream err) {
        var cli = new CommandLine(new IrisCli(stdin, terminal))
                .setOut(utf8(out))
                .setErr(utf8(err))
                .setCaseInsensitiveEnumValuesAllowed(true)
                // "@name" is ordinary paste content, not a request to read arguments from a file.
                .setExpandAtFiles(false)
                // A short error and a pointer to --help, rather than the whole usage page.
                .setParameterExceptionHandler((ex, args) -> {
                    var cmd = ex.getCommandLine();
                    var errors = cmd.getErr();
                    errors.println(cmd.getColorScheme().errorText("error: " + ex.getMessage()));
                    CommandLine.UnmatchedArgumentException.printSuggestions(ex, errors);
                    errors.printf("Try '%s --help' for more information.%n", cmd.getCommandSpec().qualifiedName());
                    return EXIT_USAGE;
                })
                .setExecutionExceptionHandler((ex, cmd, parseResult) -> {
                    var message = ex instanceof ApiException || ex.getMessage() != null ? ex.getMessage() : ex.toString();
                    cmd.getErr().println(cmd.getColorScheme().errorText("error: " + message));
                    return ex instanceof ApiException api ? api.exitCode() : EXIT_ERROR;
                });
        // Content is the last thing on the line: once it starts, every remaining word is content,
        // even words that look like options.
        cli.getSubcommands().get("create").setStopAtPositional(true);
        return cli;
    }

    public static int run(String[] args, InputStream stdin, Terminal terminal, OutputStream out, OutputStream err) {
        var cli = commandLine(stdin, terminal, out, err);
        try {
            return cli.execute(args);
        } finally {
            cli.getOut().flush();
            cli.getErr().flush();
        }
    }

    public static void main(String[] args) {
        System.exit(run(args, System.in, Terminal.system(), System.out, System.err));
    }

    private static PrintWriter utf8(OutputStream stream) {
        return new PrintWriter(new OutputStreamWriter(stream, StandardCharsets.UTF_8), true);
    }

    static class VersionProvider implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            return new String[]{"iris " + BuildInfo.VERSION};
        }
    }
}
