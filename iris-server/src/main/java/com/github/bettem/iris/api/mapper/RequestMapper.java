package com.github.bettem.iris.api.mapper;

import com.github.bettem.iris.api.model.CreatePasteRequest;
import com.github.bettem.iris.api.model.CreatePasteResponse;
import com.github.bettem.iris.api.model.PasteResponse;
import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import com.github.bettem.iris.domain.util.PasswordHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class RequestMapper {

    private final PasswordHasher hasher;

    public Paste toPaste(CreatePasteRequest request) {
        // Unknown values are rejected (400) when the JSON is read, as the schema's visibility is an enum.
        if (request.getVisibility() == null) {
            throw new BadRequestException("Paste visibility cannot be null");
        }
        var visibility = PasteVisibility.valueOf(request.getVisibility().name());
        if (request.getContent() == null) {
            throw new BadRequestException("Content cannot be blank");
        }
        if (visibility == PasteVisibility.PRIVATE && request.getPassword() == null) {
            throw new BadRequestException("Private pastes require a password");
        } else if (visibility == PasteVisibility.PUBLIC && request.getPassword() != null) {
            throw new BadRequestException("A public paste cannot have a password");
        }
        PasswordHash hash = null;
        if (request.getPassword() != null) {
            hash = hasher.hash(request.getPassword());
        }
        Instant expiresAt = null;
        if (request.getExpirationMinutes() != null) {
            if (request.getExpirationMinutes() < 0) {
                throw new BadRequestException("Expiration minutes can't be negative");
            }
            expiresAt = Instant.now().plus(request.getExpirationMinutes(), ChronoUnit.MINUTES);
        }
        return new Paste(PasteId.generate(), PasteName.generate(), request.getTitle(), request.getContent(), request.getLanguage(), visibility, hash, Instant.now(), Instant.now(), expiresAt);
    }

    public PasteResponse toPasteResponse(Paste paste) {
        var resp = new PasteResponse();
        resp.setId(paste.getId().value());
        resp.setName(paste.getName().value());
        resp.setTitle(paste.getTitle());
        resp.setContent(paste.getContent());
        resp.setLanguage(paste.getLanguage());
        resp.setVisibility(com.github.bettem.iris.api.model.PasteVisibility.valueOf(paste.getVisibility().name()));
        resp.setCreatedAt(offset(paste.getCreatedAt()));
        resp.setUpdatedAt(offset(paste.getUpdatedAt()));
        if (paste.getExpiresAt() != null) {
            resp.setExpiresAt(offset(paste.getExpiresAt()));
        }
        return resp;
    }

    public CreatePasteResponse toCreatePasteResponse(Paste paste) {
        var resp = new CreatePasteResponse();
        resp.setId(paste.getId().value());
        resp.setName(paste.getName().value());
        resp.setUrl("Hmmm todo");
        resp.setCreatedAt(offset(paste.getCreatedAt()));
        resp.setUpdatedAt(offset(paste.getUpdatedAt()));
        if (paste.getExpiresAt() != null) {
            resp.setExpiresAt(offset(paste.getExpiresAt()));
        }
        return resp;
    }

    private static OffsetDateTime offset(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
