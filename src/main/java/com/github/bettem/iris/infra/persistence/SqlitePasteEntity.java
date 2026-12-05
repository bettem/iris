package com.github.bettem.iris.infra.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pastes")
public record SqlitePasteEntity(

        @Id
        String id,

        String name,

        String title,

        String content,

        String language,

        String visibility,

        @Column(name="password_hash")
        String passwordHash,

        @Column(name="created_at")
        Long createdAt,

        @Column(name="updated_at")
        Long updatedAt,

        @Column(name="expires_at")
        Long expiresAt
) {
}