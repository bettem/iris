package com.github.bettem.iris.cli;

/**
 * The Iris server answered with an error, or could not be reached ({@link #status()} is 0).
 * The message is meant to be shown to the user as-is.
 */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
        this.status = 0;
    }

    /** HTTP status code, or 0 if no response was received. */
    public int status() {
        return status;
    }

    /** Process exit code for this failure. See {@link IrisCli} for the full list. */
    public int exitCode() {
        return switch (status) {
            case 404, 410 -> IrisCli.EXIT_NOT_FOUND;
            case 401, 403 -> IrisCli.EXIT_PASSWORD;
            default -> IrisCli.EXIT_ERROR;
        };
    }
}
