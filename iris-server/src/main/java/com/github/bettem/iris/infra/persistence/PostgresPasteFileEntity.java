package com.github.bettem.iris.infra.persistence;

public record PostgresPasteFileEntity(
        int seq,
        String title,
        String language,
        String content
) {
}
