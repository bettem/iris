package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.repository.PasteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class GetPasteUseCaseImpl implements GetPasteUseCase {

    private final PasteRepository pasteRepository;

    @Override
    public Paste execute(PasteId id) {
        if (id == null) {
            throw new PasteNotFoundException("ID must be provided");
        }
        var p = pasteRepository.findById(id);
        if (p.isEmpty()) {
            throw new PasteNotFoundException("No paste found with ID of '%s'".formatted(id.value()));
        }
        if (p.get().getPasswordHash() != null) {
            throw new PastePasswordRequiredException("Paste requires password to access");
        }
        return p.get();
    }
}
