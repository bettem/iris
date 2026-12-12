package com.github.bettem.iris.infra.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DatabaseEnvironmentInitializer")
class DatabaseEnvironmentInitializerTest {

    private final DatabaseEnvironmentInitializer initializer = new DatabaseEnvironmentInitializer();

    private void fire(MockEnvironment env) {
        initializer.onApplicationEvent(new ApplicationEnvironmentPreparedEvent(
                new DefaultBootstrapContext(), new SpringApplication(), new String[0], env));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sqlite", "h2", "postgresql"})
    @DisplayName("accepts every supported engine")
    void acceptsSupportedEngines(String engine) {
        assertThatCode(() -> fire(new MockEnvironment().withProperty("app.database.engine", engine)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"postgres", "SQLITE", ""})
    @DisplayName("rejects an unsupported engine with a clear message")
    void rejectsUnsupportedEngine(String engine) {
        assertThatThrownBy(() -> fire(new MockEnvironment().withProperty("app.database.engine", engine)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("IRIS_DB_ENGINE");
    }

    @Test
    @DisplayName("rejects a missing engine")
    void rejectsMissingEngine() {
        assertThatThrownBy(() -> fire(new MockEnvironment()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("creates the data directory, including parents")
    void createsDataDirectory(@TempDir Path tmp) {
        var dataDir = tmp.resolve("nested/data");

        fire(new MockEnvironment()
                .withProperty("app.database.engine", "sqlite")
                .withProperty("app.database.data-dir", dataDir.toString()));

        assertThat(dataDir).isDirectory();
    }
}
