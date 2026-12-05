package com.github.bettem.iris.api.model;

import lombok.Data;

import java.time.ZonedDateTime;

@Data
public class PasteResponse {
    private String id;
    private String name;
    private String title;
    private String content;
    private String language;
    private String visibility;
    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;
    private ZonedDateTime expiresAt;
}
