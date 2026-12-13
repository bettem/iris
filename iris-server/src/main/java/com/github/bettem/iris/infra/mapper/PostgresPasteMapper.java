package com.github.bettem.iris.infra.mapper;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import com.github.bettem.iris.infra.persistence.PostgresPasteEntity;
import com.github.bettem.iris.infra.persistence.PostgresPasteFileEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PostgresPasteMapper implements PasteMapper<PostgresPasteEntity> {

    public PostgresPasteEntity toEntity(Paste paste) {
        return new PostgresPasteEntity(
                paste.getId().value(),
                paste.getName().value(),
                paste.getTitle(),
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
                        : paste.getExpiresAt().toEpochMilli(),
                paste.getFiles().stream()
                        .map(file -> new PostgresPasteFileEntity(file.sequence(), file.title(), file.language(), file.content()))
                        .toList()
        );
    }

    public Paste toDomain(PostgresPasteEntity entity) {
        return new Paste(
                new PasteId(entity.id()),
                new PasteName(entity.name()),
                entity.title(),
                entity.files().stream()
                        .map(file -> new PasteFile(file.seq(), file.title(), file.language(), file.content()))
                        .toList(),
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
