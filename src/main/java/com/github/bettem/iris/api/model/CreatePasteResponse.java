package com.github.bettem.iris.api.model;

import lombok.Data;

import java.time.ZonedDateTime;

@Data
public class CreatePasteResponse {
    private String id;
    private String name;
    private String url;
    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;
    private ZonedDateTime expiresAt;
}
