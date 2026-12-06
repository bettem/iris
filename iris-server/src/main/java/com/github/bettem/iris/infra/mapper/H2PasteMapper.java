package com.github.bettem.iris.infra.mapper;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import com.github.bettem.iris.infra.persistence.H2PasteEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class H2PasteMapper implements PasteMapper<H2PasteEntity> {

    public H2PasteEntity toEntity(Paste paste) {
        return new H2PasteEntity(
                paste.getId().value(),
                paste.getName().value(),
                paste.getTitle(),
                paste.getContent(),
                paste.getLanguage(),
                paste.getVisibility().name(),
                paste.getPasswordHash() == null
                        ? null
                        : paste.getPasswordHash().value(),
                paste.getCreatedAt().toEpochMilli(),
                paste.getUpdatedAt() == null
                        ? null
                        : paste.getUpdatedAt().toEpochMilli(),
                paste.getExpiresAt() == null
                        ? null
                        : paste.getExpiresAt().toEpochMilli()
        );
    }

    public Paste toDomain(H2PasteEntity entity) {
        return new Paste(
                new PasteId(entity.id()),
                new PasteName(entity.name()),
                entity.title(),
                entity.content(),
                entity.language(),
                PasteVisibility.valueOf(entity.visibility()),
                entity.passwordHash() == null
                        ? null
                        : new PasswordHash(entity.passwordHash()),
                Instant.ofEpochMilli(entity.createdAt()),
                Instant.ofEpochMilli(entity.updatedAt()),
                entity.expiresAt() == null
                        ? null
                        : Instant.ofEpochMilli(entity.expiresAt())
        );
    }
}