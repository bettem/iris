package com.github.bettem.iris.domain.exception;

public class PasteExpiredException extends RuntimeException {
    public PasteExpiredException(String message) {
        super(message);
    }
}