package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.repository.PasteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CreatePasteUseCaseImpl implements CreatePasteUseCase {

    private final PasteRepository pasteRepository;

    @Override
    public void execute(Paste paste) {
        pasteRepository.save(paste);
    }

}
