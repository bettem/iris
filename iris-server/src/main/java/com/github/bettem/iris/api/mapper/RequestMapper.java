package com.github.bettem.iris.api.mapper;

import com.github.bettem.iris.api.model.CreatePasteRequest;
import com.github.bettem.iris.api.model.CreatePasteResponse;
import com.github.bettem.iris.api.model.PasteResponse;
import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.exception.TooManyFilesException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.model.PasteFileSummary;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import com.github.bettem.iris.domain.util.PasswordHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestMapper {

    public static final int MAX_TITLE_LENGTH = 255;

    private final PasswordHasher hasher;

    public Paste toPaste(CreatePasteRequest request) {
        // Unknown values are rejected (400) when the JSON is read, as the schema's visibility is an enum.
        if (request.getVisibility() == null) {
            throw new BadRequestException("Paste visibility cannot be null");
        }
        var visibility = PasteVisibility.valueOf(request.getVisibility().name());
        if (request.getTitle() != null && request.getTitle().length() > MAX_TITLE_LENGTH) {
            throw new BadRequestException("Title must be at most %d characters".formatted(MAX_TITLE_LENGTH));
        }
        var files = toFiles(request.getFiles());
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
        return new Paste(PasteId.generate(), PasteName.generate(), request.getTitle(), files, visibility, hash, Instant.now(), Instant.now(), expiresAt);
    }

    private static List<PasteFile> toFiles(List<com.github.bettem.iris.api.model.PasteFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("A paste needs at least one file");
        }
        if (files.size() > Paste.MAX_FILES) {
            throw new TooManyFilesException(files.size(), Paste.MAX_FILES);
        }
        var sequences = new HashSet<Integer>();
        return files.stream().map(file -> {
            if (file == null) {
                throw new BadRequestException("Files cannot be null");
            }
            if (file.getSequence() == null) {
                throw new BadRequestException("Every file needs a sequence");
            }
            if (file.getSequence() < 0) {
                throw new BadRequestException("File sequence cannot be negative");
            }
            if (!sequences.add(file.getSequence())) {
                throw new BadRequestException("File sequence %d is used more than once".formatted(file.getSequence()));
            }
            if (file.getContent() == null) {
                throw new BadRequestException("File %d has no content".formatted(file.getSequence()));
            }
            if (file.getTitle() != null && file.getTitle().length() > MAX_TITLE_LENGTH) {
                throw new BadRequestException("File %d title must be at most %d characters"
                        .formatted(file.getSequence(), MAX_TITLE_LENGTH));
            }
            return new PasteFile(file.getSequence(), file.getTitle(), file.getLanguage(), file.getContent());
        }).toList();
    }

    public PasteResponse toPasteResponse(Paste paste) {
        var resp = new PasteResponse();
        resp.setId(paste.getId().value());
        resp.setName(paste.getName().value());
        resp.setTitle(paste.getTitle());
        resp.setFiles(paste.getFiles().stream().map(RequestMapper::toFileResponse).toList());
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
        resp.setUrl("/api/pastes/" + paste.getId().value());
        resp.setCreatedAt(offset(paste.getCreatedAt()));
        resp.setUpdatedAt(offset(paste.getUpdatedAt()));
        if (paste.getExpiresAt() != null) {
            resp.setExpiresAt(offset(paste.getExpiresAt()));
        }
        return resp;
    }

    public com.github.bettem.iris.api.model.PasteSummary toPasteSummary(PasteSummary summary) {
        var resp = new com.github.bettem.iris.api.model.PasteSummary();
        resp.setId(summary.id().value());
        resp.setName(summary.name().value());
        resp.setTitle(summary.title());
        resp.setFiles(summary.files().stream().map(RequestMapper::toFileSummary).toList());
        resp.setSize(summary.size());
        resp.setCreatedAt(offset(summary.createdAt()));
        if (summary.expiresAt() != null) {
            resp.setExpiresAt(offset(summary.expiresAt()));
        }
        return resp;
    }

    private static com.github.bettem.iris.api.model.PasteFileSummary toFileSummary(PasteFileSummary file) {
        var resp = new com.github.bettem.iris.api.model.PasteFileSummary();
        resp.setSequence(file.sequence());
        resp.setTitle(file.title());
        resp.setLanguage(file.language());
        resp.setSize(file.size());
        return resp;
    }

    private static com.github.bettem.iris.api.model.PasteFile toFileResponse(PasteFile file) {
        var resp = new com.github.bettem.iris.api.model.PasteFile();
        resp.setSequence(file.sequence());
        resp.setTitle(file.title());
        resp.setLanguage(file.language());
        resp.setContent(file.content());
        return resp;
    }

    private static OffsetDateTime offset(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
