package com.github.bettem.iris.infra.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs against the real UI build from the iris-ui jar on the classpath. No controllers are loaded. */
@WebMvcTest(controllers = WebUiConfig.class)
@DisplayName("Web UI serving")
class WebUiConfigTest {

    private static final String UI = "<div id=\"root\">";

    @Autowired
    MockMvc mvc;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/index.html", "/pastes", "/pastes/abc", "/p/abc/raw", "/apis", "/settings/deep/route"})
    @DisplayName("serves the UI for its pages and client-side routes")
    void servesUi(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(UI)));
    }

    @Test
    @DisplayName("/ is Spring Boot's welcome page: a forward to index.html (MockMvc doesn't follow forwards)")
    void root() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    @Test
    @DisplayName("serves the UI's static files as they are")
    void servesFiles() throws Exception {
        mvc.perform(get("/favicon.svg"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/api/nope", "/api/pastes/x/y/z", "/actuator/nope", "/assets/missing.js",
            "/missing.png", "/v3/api-docs/nope"})
    @DisplayName("404s for server paths and missing files instead of serving the UI")
    void notFound(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }
}
