package com.github.bettem.iris.api.controller;

import com.github.bettem.iris.api.mapper.RequestMapper;
import com.github.bettem.iris.api.model.*;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.services.CreatePasteUseCase;
import com.github.bettem.iris.domain.services.GetPasteUseCase;
import com.github.bettem.iris.domain.services.GetRawPasteUseCase;
import com.github.bettem.iris.domain.services.UnlockPasteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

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
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePasteResponse create(@RequestBody CreatePasteRequest request) {
        var paste = mapper.toPaste(request);
        createPasteUseCase.execute(paste);
        return mapper.toCreatePasteResponse(paste);
    }

    @GetMapping("/{id}")
    public PasteResponse get(@PathVariable String id) {
        var pasteId = new PasteId(id);
        var paste = getPaste.execute(pasteId);
        return mapper.toPasteResponse(paste);
    }

    @PostMapping("/{id}/unlock")
    public PasteResponse unlock(@PathVariable String id, @RequestBody UnlockPasteRequest request) {
        var pasteId = new PasteId(id);
        var paste = unlockPaste.execute(pasteId, request.getPassword());
        return mapper.toPasteResponse(paste);
    }

    @GetMapping("/{id}/raw")
    public ResponseEntity<String> getRaw(@PathVariable String id, @RequestBody(required = false) GetRawPasteRequest request) {
        var pasteId = new PasteId(id);
        var password = Optional.ofNullable(request).map(GetRawPasteRequest::getPassword);
        var paste = getRawPaste.execute(pasteId, password);
        return ResponseEntity.ok()
                .contentType(TEXT_PLAIN_UTF8)
                .body(paste.getContent());
    }

    private static final MediaType TEXT_PLAIN_UTF8 = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);
}