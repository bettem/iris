package com.github.bettem.iris.cli;

import com.github.bettem.iris.api.model.CreatePasteRequest;
import com.github.bettem.iris.api.model.PasteFile;
import com.github.bettem.iris.api.model.PasteVisibility;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "create",
        mixinStandardHelpOptions = true,
        description = {
                "Create a paste.",
                "",
                "CONTENT comes last. Quote it to keep newlines and spacing exactly; unquoted words are joined with "
                        + "single spaces. Everything from the first word of CONTENT on is content, even if it looks "
                        + "like an option.",
                "With no CONTENT, or CONTENT of '-', the content is read from stdin.",
                "",
                "Repeat --file to make a paste of several files, in the order given. Each file is titled with its "
                        + "file name.",
                "",
        },
        footerHeading = "%nExamples:%n",
        footer = {
                "  iris create hello world",
                "  iris create --title \"Notes\" --language markdown $'# Notes\\n- one\\n- two'",
                "  git diff | iris create --language diff --expires 1d",
                "  iris create --file build.log --quiet",
                "  iris create --title \"Repro\" -f Main.java -f pom.xml",
                "  iris create -p --title secret < secrets.txt",
        })
public class CreateCommand implements Callable<Integer> {

    static final int MAX_FILES = 20;

    @ParentCommand
    IrisCli parent;

    @Spec
    CommandSpec spec;

    @Option(names = {"-t", "--title"}, paramLabel = "TITLE", description = "Title of the paste.")
    String title;

    @Option(names = {"-l", "--language"}, paramLabel = "LANGUAGE",
            description = "Language for syntax highlighting, e.g. java, python, markdown. Applies to every file.")
    String language;

    @Option(names = "--visibility",
            paramLabel = "VISIBILITY",
            description = "One of: ${COMPLETION-CANDIDATES}. Default: PRIVATE when a password is given, else PUBLIC.")
    PasteVisibility visibility;

    @Mixin
    PasswordOptions password;

    @Option(names = {"-e", "--expires"},
            paramLabel = "DURATION",
            converter = ExpiryConverter.class,
            description = "Delete the paste after this long: minutes (90) or 30m, 2h, 7d, 1w. Default: never.")
    Integer expiresInMinutes;

    @Option(names = {"-f", "--file"}, paramLabel = "PATH",
            description = "Read the content from a file instead. Repeat for a paste of several files (at most " + MAX_FILES + ").")
    List<Path> files;

    @Option(names = {"-q", "--quiet"}, description = "Print only the new paste's id.")
    boolean quiet;

    @Option(names = "--json", description = "Print the server's JSON response.")
    boolean json;

    @Parameters(paramLabel = "CONTENT", arity = "0..*", description = "The paste content.")
    List<String> content;

    @Override
    public Integer call() {
        if (quiet && json) {
            throw new ParameterException(spec.commandLine(), "Use either --quiet or --json, not both");
        }
        var pass = password.resolve(spec, parent.terminal());
        var request = new CreatePasteRequest();
        request.setTitle(title);
        request.setFiles(readFiles());
        request.setVisibility(resolveVisibility(pass.isPresent()));
        request.setPassword(pass.orElse(null));
        request.setExpirationMinutes(expiresInMinutes);

        var client = parent.client();
        var result = client.create(request);
        var out = spec.commandLine().getOut();
        var created = result.value();
        if (json) {
            out.println(result.body());
        } else if (quiet) {
            out.println(created.getId());
        } else {
            out.printf("Created %s (%s)%n", created.getName(), request.getVisibility());
            out.printf("  id:      %s%n", created.getId());
            out.printf("  url:     %s%n", client.pasteUrl(created.getId()));
            var pasteFiles = request.getFiles();
            if (pasteFiles.size() == 1) {
                out.printf("  raw:     %s%n", client.rawUrl(created.getId(), pasteFiles.getFirst().getSequence()));
            } else {
                out.printf("  files:%n");
                for (var file : pasteFiles) {
                    out.printf("    %d %s  %s%n", file.getSequence(), file.getTitle(),
                            client.rawUrl(created.getId(), file.getSequence()));
                }
            }
            if (created.getExpiresAt() != null) {
                out.printf("  expires: %s%n", Format.dateTime(created.getExpiresAt()));
            }
        }
        return IrisCli.EXIT_OK;
    }

    private PasteVisibility resolveVisibility(boolean hasPassword) {
        if (visibility == null) {
            return hasPassword ? PasteVisibility.PRIVATE : PasteVisibility.PUBLIC;
        }
        if (visibility == PasteVisibility.PRIVATE && !hasPassword) {
            throw new ParameterException(spec.commandLine(), "PRIVATE pastes need a password: add -p or --password");
        }
        if (visibility != PasteVisibility.PRIVATE && hasPassword) {
            throw new ParameterException(spec.commandLine(),
                    "Only PRIVATE pastes can have a password (got --visibility %s)".formatted(visibility));
        }
        return visibility;
    }

    private List<PasteFile> readFiles() {
        if (files != null && !files.isEmpty()) {
            if (content != null && !content.isEmpty()) {
                throw new ParameterException(spec.commandLine(), "Give the content either as CONTENT or with --file, not both");
            }
            if (files.size() > MAX_FILES) {
                throw new ParameterException(spec.commandLine(),
                        "A paste can have at most %d files, got %d".formatted(MAX_FILES, files.size()));
            }
            var result = new ArrayList<PasteFile>();
            for (Path path : files) {
                var text = readFile(path);
                if (text.isEmpty()) {
                    throw new ParameterException(spec.commandLine(), "%s is empty".formatted(path));
                }
                var name = path.getFileName();
                result.add(pasteFile(result.size() + 1, name == null ? path.toString() : name.toString(), text));
            }
            return result;
        }
        String text;
        if (content == null || content.isEmpty() || content.equals(List.of("-"))) {
            text = readStdin();
        } else {
            text = String.join(" ", content);
        }
        if (text.isEmpty()) {
            throw new ParameterException(spec.commandLine(), "The paste content is empty");
        }
        return List.of(pasteFile(1, null, text));
    }

    private PasteFile pasteFile(int sequence, String fileTitle, String text) {
        var file = new PasteFile();
        file.setSequence(sequence);
        file.setTitle(fileTitle);
        file.setLanguage(language);
        file.setContent(text);
        return file;
    }

    private String readFile(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ParameterException(spec.commandLine(), "Cannot read %s: %s".formatted(path, e.getMessage()));
        }
    }

    private String readStdin() {
        if (parent.terminal().stdinIsTerminal()) {
            spec.commandLine().getErr().println("Reading content from stdin; finish with Ctrl-D (Ctrl-Z then Enter on Windows).");
        }
        try {
            return new String(parent.stdin().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read stdin", e);
        }
    }
}
