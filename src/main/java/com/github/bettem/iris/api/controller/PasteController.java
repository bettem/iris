package com.github.bettem.iris.api.controller;

import com.github.bettem.iris.api.mapper.RequestMapper;
import com.github.bettem.iris.api.model.CreatePasteRequest;
import com.github.bettem.iris.api.model.CreatePasteResponse;
import com.github.bettem.iris.api.model.PasteResponse;
import com.github.bettem.iris.api.model.UnlockPasteRequest;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.services.CreatePasteUseCase;
import com.github.bettem.iris.domain.services.GetPasteUseCase;
import com.github.bettem.iris.domain.services.GetRawPasteUseCase;
import com.github.bettem.iris.domain.services.UnlockPasteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/pastes")
public class PasteController {

    private final CreatePasteUseCase createPasteUseCase;
    private final GetPasteUseCase getPaste;
    private final GetRawPasteUseCase getRawPaste;
    private final UnlockPasteUseCase unlockPaste;
    private final RequestMapper mapper;

    @PostMapping
    public CreatePasteResponse create(@RequestBody CreatePasteRequest request) {
        var paste = mapper.map(request);
        createPasteUseCase.execute(paste);
    }

    @GetMapping("/{id}")
    public PasteResponse get(@PathVariable String id) {
        var pasteId = new PasteId(id);
        var paste = getPaste.execute(pasteId);
        return mapper.map(paste);
    }

    @PostMapping("/{id}/unlock")
    public PasteResponse unlock(@PathVariable String id, @RequestBody UnlockPasteRequest request) {
        var pasteId = new PasteId(id);
        var paste = unlockPaste.execute(pasteId, request.getPassword());
        return mapper.map(paste);
    }

    @GetMapping("/{id}/raw")
    public ResponseEntity<String> getRaw(@PathVariable String id) {
        var pasteId = new PasteId(id);
        var paste = getPaste.execute(pasteId);
        return new ResponseEntity<>(paste.getContent(), HttpStatus.OK);
    }
}