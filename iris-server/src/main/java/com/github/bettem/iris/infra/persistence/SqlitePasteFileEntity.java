package com.github.bettem.iris.infra.persistence;

public record SqlitePasteFileEntity(
        int seq,
        String title,
        String language,
        String content
) {
}
