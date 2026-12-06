package com.github.bettem.iris.cli;

import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;

import java.util.Optional;

/** {@code -p} to prompt for a password with hidden input, or {@code --password=VALUE} for scripts. */
public class PasswordOptions {

    @Option(names = {"-p", "--prompt-password"},
            description = "Prompt for the paste password on the terminal (input is hidden).")
    boolean prompt;

    @Option(names = "--password",
            paramLabel = "PASSWORD",
            description = "Paste password given directly. Ends up in shell history; prefer -p when typing by hand.")
    String given;

    Optional<String> resolve(CommandSpec spec, Terminal terminal) {
        if (prompt && given != null) {
            throw new ParameterException(spec.commandLine(), "Use either -p/--prompt-password or --password, not both");
        }
        String password = given;
        if (prompt) {
            var typed = terminal.readPassword("Password: ").orElseThrow(() -> new ParameterException(spec.commandLine(),
                    "-p needs an interactive terminal to prompt on; use --password=PASSWORD in scripts"));
            password = new String(typed);
        }
        if (password != null && password.isEmpty()) {
            throw new ParameterException(spec.commandLine(), "Password cannot be empty");
        }
        return Optional.ofNullable(password);
    }
}
