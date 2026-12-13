package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadRequestException;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.domain.repository.PasteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ListPublicPastesUseCaseImpl implements ListPublicPastesUseCase {

    private final PasteRepository pasteRepository;

    @Override
    public List<PasteSummary> execute(String query, int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BadRequestException("Limit must be between 1 and %d".formatted(MAX_LIMIT));
        }
        var trimmed = query == null ? "" : query.strip();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("Search text can be at most %d characters".formatted(MAX_QUERY_LENGTH));
        }
        return pasteRepository.findPublic(trimmed.isEmpty() ? null : trimmed, Instant.now(), limit);
    }
}
