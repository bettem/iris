package com.github.bettem.iris.cli;

import java.util.Optional;

/** The interactive terminal, if there is one. Abstracted so tests can drive prompts. */
public interface Terminal {

    /** True when stdin is a person typing, rather than a pipe or file. */
    boolean stdinIsTerminal();

    /** Prompt on the terminal with hidden input. Empty when there is no terminal to prompt on. */
    Optional<char[]> readPassword(String prompt);

    /** The real terminal (via {@link System#console()}). Prompts never go to stdout. */
    static Terminal system() {
        var console = System.console();
        var interactive = console != null && console.isTerminal();
        return new Terminal() {
            @Override
            public boolean stdinIsTerminal() {
                return interactive;
            }

            @Override
            public Optional<char[]> readPassword(String prompt) {
                return interactive ? Optional.ofNullable(console.readPassword("%s", prompt)) : Optional.empty();
            }
        };
    }

    /** No terminal: stdin is not interactive and prompting is impossible. */
    static Terminal none() {
        return new Terminal() {
            @Override
            public boolean stdinIsTerminal() {
                return false;
            }

            @Override
            public Optional<char[]> readPassword(String prompt) {
                return Optional.empty();
            }
        };
    }
}
