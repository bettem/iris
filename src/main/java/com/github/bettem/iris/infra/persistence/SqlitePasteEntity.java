package com.github.bettem.iris.infra.persistence;

/**
 * Row shape of the {@code pastes} table as stored by SQLite.
 * Timestamps are epoch milliseconds.
 */
public record SqlitePasteEntity(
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
) {
}