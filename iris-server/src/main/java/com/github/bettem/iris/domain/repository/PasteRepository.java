package com.github.bettem.iris.domain.repository;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteSummary;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PasteRepository {

    Optional<Paste> findById(PasteId id);

    Optional<Paste> findByName(String name);

    void save(Paste paste);

    /**
     * Public pastes not expired at {@code now}, newest first. A non-blank {@code query} keeps only those whose
     * name, file title or file language contains it, ignoring case.
     */
    List<PasteSummary> findPublic(String query, Instant now, int limit);

    int count();
}
