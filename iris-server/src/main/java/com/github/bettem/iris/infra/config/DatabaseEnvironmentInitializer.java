package com.github.bettem.iris.infra.config;

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public class DatabaseEnvironmentInitializer implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    /** Must match the {@code havingValue} of each {@code PasteRepository} implementation. */
    public static final Set<String> SUPPORTED_ENGINES = Set.of("sqlite", "h2", "postgresql");

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        var env = event.getEnvironment();

        String engine = env.getProperty("app.database.engine");
        if (engine == null || !SUPPORTED_ENGINES.contains(engine)) {
            throw new IllegalStateException(
                    "Unsupported database engine '%s' (set via IRIS_DB_ENGINE / app.database.engine). Supported: %s"
                            .formatted(engine, SUPPORTED_ENGINES));
        }

        String dataDir = env.getProperty("app.database.data-dir");
        if (dataDir == null || dataDir.isBlank()) {
            return;
        }
        try {
            Files.createDirectories(Path.of(dataDir));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create data directory '%s'".formatted(dataDir), e);
        }
    }
}
