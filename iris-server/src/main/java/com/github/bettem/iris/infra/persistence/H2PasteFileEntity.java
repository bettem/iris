package com.github.bettem.iris.infra.persistence;

public record H2PasteFileEntity(
        int seq,
        String title,
        String language,
        String content
) {
}
