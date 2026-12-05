package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;

public interface UnlockPasteUseCase {

    Paste execute(PasteId id, String password);

}
