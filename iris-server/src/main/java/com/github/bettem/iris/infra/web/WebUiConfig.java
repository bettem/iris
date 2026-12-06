package com.github.bettem.iris.infra.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.util.Set;

/**
 * Serves the React UI (the iris-ui jar puts its build in classpath:/static/):
 * <ul>
 *   <li>files that exist (/, /index.html, /assets/index-abc123.js, /favicon.svg) are served as they are;</li>
 *   <li>client-side routes (/pastes/abc: no file extension) get index.html, so the browser router takes over;</li>
 *   <li>anything else, including unknown /api/... paths and missing files, stays a 404.</li>
 * </ul>
 * Controllers (/api/pastes/...), actuator and Swagger UI have their own, more specific mappings and win over this.
 */
@Configuration
// Registered before Spring Boot's default static resource handler for /**, which then backs off.
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebUiConfig implements WebMvcConfigurer {

    private static final String INDEX = "index.html";

    /** First path segments that belong to the server, never to the UI. */
    private static final Set<String> SERVER_PATHS = Set.of("api", "actuator", "swagger-ui", "v3", "error");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new UiResourceResolver());
    }

    static boolean isClientRoute(String path) {
        var firstSegment = path.contains("/") ? path.substring(0, path.indexOf('/')) : path;
        var lastSegment = path.substring(path.lastIndexOf('/') + 1);
        return !SERVER_PATHS.contains(firstSegment) && !lastSegment.contains(".");
    }

    private static final class UiResourceResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            var file = super.getResource(resourcePath, location);
            if (file != null || !isClientRoute(resourcePath)) {
                return file;
            }
            return super.getResource(INDEX, location);
        }
    }
}
