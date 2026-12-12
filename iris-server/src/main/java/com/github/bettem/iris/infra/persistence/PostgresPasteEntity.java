package com.github.bettem.iris.infra.persistence;

public record PostgresPasteEntity(
        String id,
        String name,
        String title,
        String content,
        String language,
        String visibility,
        String passwordHash,
        Long createdAt,
        Long updatedAt,
        Long expiresAt
) {}