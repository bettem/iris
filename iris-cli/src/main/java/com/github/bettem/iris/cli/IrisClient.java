package com.github.bettem.iris.cli;

import com.github.bettem.iris.api.model.CreatePasteRequest;
import com.github.bettem.iris.api.model.CreatePasteResponse;
import com.github.bettem.iris.api.model.PasteResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Small HTTP client for the Iris REST API ({@code /api/pastes}). Shares the request/response
 * models with the server so the two stay in step.
 */
public class IrisClient {

    /** Header carrying a paste's password. Must match {@code PasteController.PASSWORD_HEADER}. */
    public static final String PASSWORD_HEADER = "X-Paste-Password";

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final URI server;
    private final HttpClient http;
    private final JsonMapper json;

    public IrisClient(String server) {
        this.server = parseServer(server);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.json = JsonMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }

    /** A parsed response together with the exact JSON the server sent (for {@code --json}). */
    public record Result<T>(T value, String body) {
    }

    public Result<CreatePasteResponse> create(CreatePasteRequest request) {
        var http = HttpRequest.newBuilder(pastes(""))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(request), StandardCharsets.UTF_8))
                .build();
        var body = send(http);
        return new Result<>(parse(body, CreatePasteResponse.class), body);
    }

    public Result<PasteResponse> get(String id, Optional<String> password) {
        var body = send(withPassword(HttpRequest.newBuilder(pasteUrl(id)), password)
                .header("Accept", "application/json")
                .build());
        return new Result<>(parse(body, PasteResponse.class), body);
    }

    public String raw(String id, int sequence, Optional<String> password) {
        return send(withPassword(HttpRequest.newBuilder(rawUrl(id, sequence)), password)
                .header("Accept", "text/plain")
                .build());
    }

    public URI pasteUrl(String id) {
        return pastes("/" + encodePathSegment(id));
    }

    public URI rawUrl(String id, int sequence) {
        return pastes("/" + encodePathSegment(id) + "/files/" + sequence + "/raw");
    }

    public URI server() {
        return server;
    }

    private HttpRequest.Builder withPassword(HttpRequest.Builder request, Optional<String> password) {
        request.timeout(TIMEOUT).GET();
        password.ifPresent(value -> request.header(PASSWORD_HEADER, value));
        return request;
    }

    private String send(HttpRequest request) {
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (ConnectException e) {
            throw new ApiException("Could not connect to the Iris server at %s. Is it running? (set --server or IRIS_SERVER)"
                    .formatted(server), e);
        } catch (HttpTimeoutException e) {
            throw new ApiException("Timed out talking to the Iris server at %s".formatted(server), e);
        } catch (IOException e) {
            throw new ApiException("Could not talk to the Iris server at %s: %s".formatted(server, e.getMessage()), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Interrupted", e);
        }
        if (response.statusCode() / 100 != 2) {
            throw new ApiException(response.statusCode(), errorMessage(response));
        }
        return response.body();
    }

    /** Uses the {@code detail} of a ProblemDetail body when there is one. */
    private String errorMessage(HttpResponse<String> response) {
        String detail = null;
        try {
            Map<?, ?> problem = json.readValue(response.body(), Map.class);
            if (problem.get("detail") instanceof String text && !text.isBlank()) {
                detail = text;
            }
        } catch (JacksonException | IllegalArgumentException ignored) {
            // Not JSON: fall back to the status code alone.
        }
        var status = "HTTP " + response.statusCode();
        return detail == null ? status : "%s (%s)".formatted(detail, status);
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return json.readValue(body, type);
        } catch (JacksonException e) {
            throw new ApiException("Unexpected response from %s: %s".formatted(server, e.getOriginalMessage()), e);
        }
    }

    private URI pastes(String suffix) {
        return URI.create(server + "/api/pastes" + suffix);
    }

    private static String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static URI parseServer(String server) {
        if (server == null || server.isBlank()) {
            throw new IllegalArgumentException("No server given: set --server or the IRIS_SERVER environment variable");
        }
        var trimmed = server.strip().replaceAll("/+$", "");
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid server URL '%s'".formatted(server), e);
        }
        if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme()) || uri.getHost() == null) {
            throw new IllegalArgumentException(
                    "Invalid server URL '%s': expected something like http://localhost:8080".formatted(server));
        }
        return uri;
    }
}
