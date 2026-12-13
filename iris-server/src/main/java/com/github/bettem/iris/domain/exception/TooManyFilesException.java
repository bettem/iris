package com.github.bettem.iris.domain.exception;

public class TooManyFilesException extends BadRequestException {
    public TooManyFilesException(int files, int max) {
        super("A paste can have at most %d files, got %d".formatted(max, files));
    }
}
