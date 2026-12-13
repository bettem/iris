package com.github.bettem.iris.domain.model;

import com.github.bettem.iris.domain.exception.TooManyFilesException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import lombok.Data;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Data
public class Paste {

    public static final int MAX_FILES = 20;

    private final PasteId id;
    private final PasteName name;
    private final String title;
    private final List<PasteFile> files;
    private final PasteVisibility visibility;
    private final PasswordHash passwordHash;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant expiresAt;

    public Paste(
            PasteId id,
            PasteName name,
            String title,
            List<PasteFile> files,
            PasteVisibility visibility,
            PasswordHash passwordHash,
            Instant createdAt,
            Instant updatedAt,
            Instant expiresAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.title = title;
        this.files = sortedFiles(files);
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

    private static List<PasteFile> sortedFiles(List<PasteFile> files) {
        Objects.requireNonNull(files);
        if (files.isEmpty()) {
            throw new IllegalArgumentException("A paste needs at least one file");
        }
        if (files.size() > MAX_FILES) {
            throw new TooManyFilesException(files.size(), MAX_FILES);
        }
        var sequences = new HashSet<Integer>();
        for (PasteFile file : files) {
            if (!sequences.add(Objects.requireNonNull(file).sequence())) {
                throw new IllegalArgumentException("File sequence %d is used more than once".formatted(file.sequence()));
            }
        }
        return files.stream().sorted(Comparator.comparingInt(PasteFile::sequence)).toList();
    }

    public Optional<PasteFile> findFile(int sequence) {
        return files.stream().filter(file -> file.sequence() == sequence).findFirst();
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }
}