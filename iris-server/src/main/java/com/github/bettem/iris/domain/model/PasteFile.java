package com.github.bettem.iris.domain.model;

import java.util.Objects;

public record PasteFile(int sequence, String title, String language, String content) {

    public PasteFile {
        if (sequence < 0) {
            throw new IllegalArgumentException("File sequence cannot be negative");
        }
        Objects.requireNonNull(content);
    }
}
