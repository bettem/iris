package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;

import java.util.Optional;

public interface GetPasteUseCase {

    /**
     * Fetch a paste. {@code password} is only checked for password-protected (private) pastes,
     * and is ignored for any other paste.
     */
    Paste execute(PasteId id, Optional<String> password);

}
