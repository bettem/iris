package com.github.bettem.iris.api.model;

import lombok.Data;

@Data
public class CreatePasteRequest {

    private String title;
    private String content;
    private String language;
    private String visibility;
    private String password;
    private Integer expirationMinutes;
}
