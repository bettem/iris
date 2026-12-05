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
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetPasteUseCaseImpl implements GetPasteUseCase {

    private final PasteRepository pasteRepository;

    private final PasswordHasher passwordHasher;

    @Override
    public Paste execute(PasteId id, Optional<String> password) {
        if (id == null) {
            throw new PasteNotFoundException("ID must be provided");
        }
        var paste = pasteRepository.findById(id)
                .orElseThrow(() -> new PasteNotFoundException("No paste found with ID of '%s'".formatted(id.value())));

        // Checked before the password so an expired paste reveals nothing about whether it was protected.
        if (paste.isExpired(Instant.now())) {
            throw new PasteExpiredException("The paste has expired");
        }

        if (paste.getPasswordHash() != null) {
            var supplied = password.orElseThrow(
                    () -> new PastePasswordRequiredException("Paste requires password to access"));
            if (!passwordHasher.matches(supplied, paste.getPasswordHash())) {
                throw new BadPasswordException("Password did not match");
            }
        }
        return paste;
    }
}
