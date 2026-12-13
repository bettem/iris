package com.github.bettem.iris.infra.persistence;

import java.util.List;

public record PostgresPasteEntity(
        String id,
        String name,
        String title,
        String visibility,
        String passwordHash,
        Long createdAt,
        Long updatedAt,
        Long expiresAt,
        List<PostgresPasteFileEntity> files
) {
}
