package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;

import java.util.Optional;

public interface GetRawPasteUseCase {

    Paste execute(PasteId id, Optional<String> password);

}
