package com.github.bettem.iris.cli;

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
        description = "Show a paste. Password-protected pastes need -p or --password.",
        footerHeading = "%nExamples:%n",
        footer = {
                "  iris get --id 3f2c...",
                "  iris get --id 3f2c... --raw > script.py",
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

    @Option(names = "--json", description = "Print the server's JSON response.")
    boolean json;

    @Override
    public Integer call() {
        if (raw && json) {
            throw new ParameterException(spec.commandLine(), "Use either --raw or --json, not both");
        }
        var pass = password.resolve(spec, parent.terminal());
        var client = parent.client();
        var out = spec.commandLine().getOut();

        if (raw) {
            out.print(client.raw(id, pass));
            return IrisCli.EXIT_OK;
        }

        var result = client.get(id, pass);
        if (json) {
            out.println(result.body());
            return IrisCli.EXIT_OK;
        }

        var paste = result.value();
        out.printf("name:       %s%n", paste.getName());
        if (paste.getTitle() != null) {
            out.printf("title:      %s%n", paste.getTitle());
        }
        if (paste.getLanguage() != null) {
            out.printf("language:   %s%n", paste.getLanguage());
        }
        out.printf("visibility: %s%n", paste.getVisibility());
        out.printf("created:    %s%n", Format.dateTime(paste.getCreatedAt()));
        out.printf("expires:    %s%n", paste.getExpiresAt() == null ? "never" : Format.dateTime(paste.getExpiresAt()));
        out.printf("id:         %s%n", paste.getId());
        out.println();
        var content = paste.getContent();
        out.print(content);
        if (!content.endsWith("\n")) {
            out.println();
        }
        return IrisCli.EXIT_OK;
    }
}
