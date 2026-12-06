package com.github.bettem.iris.domain.model;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import lombok.Data;

import java.time.Instant;
import java.util.Objects;

@Data
public class Paste {

    private final PasteId id;
    private final PasteName name;
    private final String title;
    private final String content;
    private final String language;
    private final PasteVisibility visibility;
    private final PasswordHash passwordHash;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant expiresAt;

    public Paste(
            PasteId id,
            PasteName name,
            String title,
            String content,
            String language,
            PasteVisibility visibility,
            PasswordHash passwordHash,
            Instant createdAt,
            Instant updatedAt,
            Instant expiresAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.title = title;
        this.content = Objects.requireNonNull(content);
        this.language = language;
        this.visibility = Objects.requireNonNull(visibility);
        this.passwordHash = passwordHash;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
        this.expiresAt = expiresAt;

        if (visibility == PasteVisibility.PRIVATE && passwordHash == null) {
            throw new IllegalArgumentException(
                    "Private pastes require a password"
            );
        }

        if (visibility != PasteVisibility.PRIVATE && passwordHash != null) {
            throw new IllegalArgumentException(
                    "Only private pastes can have a password"
            );
        }
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }
}