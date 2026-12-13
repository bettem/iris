package com.github.bettem.iris.infra.persistence;

import java.util.List;

public record SqlitePasteEntity(
        String id,
        String name,
        String title,
        String visibility,
        String passwordHash,
        Long createdAt,
        Long updatedAt,
        Long expiresAt,
        List<SqlitePasteFileEntity> files
) {
}
