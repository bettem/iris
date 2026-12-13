package com.github.bettem.iris.api.controller;

import com.github.bettem.iris.api.mapper.RequestMapper;
import com.github.bettem.iris.api.model.*;
import com.github.bettem.iris.domain.exception.PasteNotFoundException;
import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.services.CreatePasteUseCase;
import com.github.bettem.iris.domain.services.GetPasteUseCase;
import com.github.bettem.iris.domain.services.ListPublicPastesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/pastes")
public class PasteController {

    public static final String PASSWORD_HEADER = "X-Paste-Password";

    private static final MediaType TEXT_PLAIN_UTF8 = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    private final CreatePasteUseCase createPasteUseCase;
    private final GetPasteUseCase getPaste;
    private final ListPublicPastesUseCase listPublicPastes;
    private final RequestMapper mapper;

    @GetMapping
    @Tags(@Tag(name= "paste"))
    @Operation(operationId = "ListPublicPastes", summary = "List public pastes", description = "Public pastes that have not expired, newest first, without their content.")
    public List<PasteSummary> list(@RequestParam(required = false) String q,
                                   @RequestParam(defaultValue = "" + ListPublicPastesUseCase.DEFAULT_LIMIT) int limit) {
        return listPublicPastes.execute(q, limit).stream().map(mapper::toPasteSummary).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Tags(@Tag(name= "paste"))
    @Operation(operationId = "CreatePaste", summary = "Create a new paste", description = "Creates a paste with the provided properties")
    public CreatePasteResponse create(@RequestBody CreatePasteRequest request) {
        var paste = mapper.toPaste(request);
        createPasteUseCase.execute(paste);
        return mapper.toCreatePasteResponse(paste);
    }

    @GetMapping("/{id}")
    @Tags(@Tag(name= "paste"))
    @Operation(operationId = "GetPaste", summary = "Retrieve a paste", description = "Get a paste by by its ID, providing its password if private.")
    public PasteResponse get(@PathVariable String id,
                             @RequestHeader(name = PASSWORD_HEADER, required = false) String password) {
        var paste = getPaste.execute(new PasteId(id), passwordFrom(password));
        return mapper.toPasteResponse(paste);
    }

    @GetMapping("/{id}/files/{sequence}/raw")
    @Tags(@Tag(name= "paste"))
    @Operation(operationId = "GetPasteFileRaw", summary = "Get one file of a paste raw", description = "Get the raw content of the paste's file with this sequence.")
    public ResponseEntity<String> getFileRaw(@PathVariable String id,
                                             @PathVariable int sequence,
                                             @RequestHeader(name = PASSWORD_HEADER, required = false) String password) {
        var paste = getPaste.execute(new PasteId(id), passwordFrom(password));
        var file = paste.findFile(sequence)
                .orElseThrow(() -> new PasteNotFoundException("Paste '%s' has no file with sequence %d".formatted(id, sequence)));
        return ResponseEntity.ok()
                .contentType(TEXT_PLAIN_UTF8)
                .body(file.content());
    }

    private static Optional<String> passwordFrom(String header) {
        return Optional.ofNullable(header).filter(value -> !value.isEmpty());
    }
}
