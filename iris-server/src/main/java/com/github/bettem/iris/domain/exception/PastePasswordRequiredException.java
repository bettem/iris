package com.github.bettem.iris.domain.exception;

public class PastePasswordRequiredException extends RuntimeException {
    public PastePasswordRequiredException(String message) {
        super(message);
    }
}
