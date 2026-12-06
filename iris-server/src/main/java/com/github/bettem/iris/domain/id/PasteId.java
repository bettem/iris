package com.github.bettem.iris.domain.id;

import java.util.Objects;
import java.util.UUID;

public record PasteId(String value) {

    public PasteId {
        Objects.requireNonNull(value);

        if (value.isBlank()) {
            throw new IllegalArgumentException("Paste ID cannot be empty");
        }
    }

    public static PasteId generate() {
        return new PasteId(UUID.randomUUID().toString());
    }
}