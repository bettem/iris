package com.github.bettem.iris.domain.model;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;

import java.time.Instant;
import java.util.List;

public record PasteSummary(
        PasteId id,
        PasteName name,
        String title,
        List<PasteFileSummary> files,
        Instant createdAt,
        Instant expiresAt
) {

    public PasteSummary {
        files = List.copyOf(files);
    }

    public long size() {
        return files.stream().mapToLong(PasteFileSummary::size).sum();
    }
}
