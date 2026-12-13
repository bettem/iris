package com.github.bettem.iris.support;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFileSummary;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.repository.PasteRepository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Test double for {@link PasteRepository}. Stores pastes in memory and records
 * every call to {@link #save(Paste)} so tests can assert on interactions.
 */
public class InMemoryPasteRepository implements PasteRepository {

    private final Map<PasteId, Paste> store = new LinkedHashMap<>();
    private final List<Paste> saved = new ArrayList<>();

    /** Seeds the repository without counting as a {@link #save(Paste)} call. */
    public InMemoryPasteRepository with(Paste... pastes) {
        for (Paste paste : pastes) {
            store.put(paste.getId(), paste);
        }
        return this;
    }

    @Override
    public Optional<Paste> findById(PasteId id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Paste> findByName(String name) {
        return store.values().stream()
                .filter(p -> name.equals(nameOf(p)))
                .findFirst();
    }

    @Override
    public void save(Paste paste) {
        saved.add(paste);
        store.put(paste.getId(), paste);
    }

    @Override
    public List<PasteSummary> findPublic(String query, Instant now, int limit) {
        var q = query == null ? null : query.toLowerCase(Locale.ROOT);
        return store.values().stream()
                .filter(p -> p.getVisibility() == PasteVisibility.PUBLIC && !p.isExpired(now))
                .filter(p -> q == null || contains(nameOf(p), q) || p.getFiles().stream()
                        .anyMatch(f -> contains(f.title(), q) || contains(f.language(), q)))
                .sorted(Comparator.comparing(Paste::getCreatedAt).reversed())
                .limit(limit)
                .map(p -> new PasteSummary(p.getId(), p.getName(), p.getTitle(),
                        p.getFiles().stream()
                                .map(f -> new PasteFileSummary(f.sequence(), f.title(), f.language(),
                                        f.content().getBytes(StandardCharsets.UTF_8).length))
                                .toList(),
                        p.getCreatedAt(), p.getExpiresAt()))
                .toList();
    }

    private static boolean contains(String text, String query) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(query);
    }

    @Override
    public int count() {
        return saved.size();
    }

    /** Every paste passed to {@link #save(Paste)}, in order. */
    public List<Paste> savedPastes() {
        return List.copyOf(saved);
    }

    public int size() {
        return store.size();
    }

    // Paste#getName may return either a String or a PasteName depending on how the model settles.
    private static String nameOf(Paste paste) {
        Object name = paste.getName();
        return name instanceof PasteName pasteName ? pasteName.value() : (String) name;
    }
}
