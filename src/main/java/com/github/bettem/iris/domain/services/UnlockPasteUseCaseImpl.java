package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.exception.BadPasswordException;
import com.github.bettem.iris.domain.exception.PasteExpiredException;
import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.exception.PastePasswordRequiredException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.repository.PasteRepository;
import com.github.bettem.iris.domain.util.PasswordHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
@RequiredArgsConstructor
public class UnlockPasteUseCaseImpl implements UnlockPasteUseCase {

    private final PasteRepository pasteRepository;

    private final PasswordHasher passwordHasher;


    @Override
    public Paste execute(PasteId id, String password) {
        if (id == null) {
            throw new PasteNotFoundException("ID must be provided");
        }
        if (password == null) {
            throw new PastePasswordRequiredException("Password must be provided");
        }
        var p = pasteRepository.findById(id);
        if (p.isEmpty()) {
            throw new PasteNotFoundException("No paste found with ID of '%s'".formatted(id.value()));
        }
        if(p.get().getExpiresAt() != null && p.get().getExpiresAt().isBefore(Instant.now())){
            throw new PasteExpiredException("The paste has expired");
        }
        if (p.get().getPasswordHash() == null) {
            throw new PastePasswordRequiredException("Password provided to a paste without a password");
        }
        if (!passwordHasher.matches(password, p.get().getPasswordHash())) {
            throw new BadPasswordException("Password did not match");
        }
        return p.get();
    }
}
