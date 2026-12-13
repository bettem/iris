package com.github.bettem.iris.cli;

import com.github.bettem.iris.api.model.PasteFile;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.util.concurrent.Callable;

@Command(
        name = "get",
        mixinStandardHelpOptions = true,
        description = {
                "Show a paste and all its files. Password-protected pastes need -p or --password.",
                "--raw prints one file: the only one, or the one chosen with --sequence.",
        },
        footerHeading = "%nExamples:%n",
        footer = {
                "  iris get --id 3f2c...",
                "  iris get --id 3f2c... --raw > script.py",
                "  iris get --id 3f2c... --raw --sequence 2 > pom.xml",
                "  iris get --id 3f2c... -p --json",
        })
public class GetCommand implements Callable<Integer> {

    @ParentCommand
    IrisCli parent;

    @Spec
    CommandSpec spec;

    @Option(names = {"-i", "--id"}, paramLabel = "ID", required = true, description = "Id of the paste.")
    String id;

    @Mixin
    PasswordOptions password;

    @Option(names = {"-r", "--raw"},
            description = "Print only the content, byte-for-byte as stored (nothing added), for piping to files.")
    boolean raw;

    @Option(names = {"-n", "--sequence"}, paramLabel = "SEQ",
            description = "With --raw: the sequence of the file to print. Needed when the paste has several files.")
    Integer sequence;

    @Option(names = "--json", description = "Print the server's JSON response.")
    boolean json;

    @Override
    public Integer call() {
        if (raw && json) {
            throw new ParameterException(spec.commandLine(), "Use either --raw or --json, not both");
        }
        if (sequence != null && !raw) {
            throw new ParameterException(spec.commandLine(), "--sequence only goes with --raw");
        }
        var pass = password.resolve(spec, parent.terminal());
        var client = parent.client();
        var out = spec.commandLine().getOut();

        if (raw && sequence != null) {
            out.print(client.raw(id, sequence, pass));
            return IrisCli.EXIT_OK;
        }

        var result = client.get(id, pass);
        var paste = result.value();
        var files = paste.getFiles();

        if (raw) {
            if (files.size() != 1) {
                var sequences = files.stream().map(f -> String.valueOf(f.getSequence())).toList();
                throw new ParameterException(spec.commandLine(),
                        "The paste has %d files: choose one with --sequence (%s)".formatted(files.size(), String.join(", ", sequences)));
            }
            out.print(files.getFirst().getContent());
            return IrisCli.EXIT_OK;
        }
        if (json) {
            out.println(result.body());
            return IrisCli.EXIT_OK;
        }

        out.printf("name:       %s%n", paste.getName());
        if (paste.getTitle() != null) {
            out.printf("title:      %s%n", paste.getTitle());
        }
        out.printf("visibility: %s%n", paste.getVisibility());
        out.printf("created:    %s%n", Format.dateTime(paste.getCreatedAt()));
        out.printf("expires:    %s%n", paste.getExpiresAt() == null ? "never" : Format.dateTime(paste.getExpiresAt()));
        out.printf("id:         %s%n", paste.getId());
        out.printf("files:      %d%n", files.size());
        for (var file : files) {
            out.println();
            out.println(fileHeader(file));
            var content = file.getContent();
            out.print(content);
            if (!content.endsWith("\n")) {
                out.println();
            }
        }
        return IrisCli.EXIT_OK;
    }

    private static String fileHeader(PasteFile file) {
        var header = new StringBuilder("--- ").append(file.getSequence());
        if (file.getTitle() != null) {
            header.append(": ").append(file.getTitle());
        }
        if (file.getLanguage() != null) {
            header.append(" (").append(file.getLanguage()).append(')');
        }
        return header.toString();
    }
}
