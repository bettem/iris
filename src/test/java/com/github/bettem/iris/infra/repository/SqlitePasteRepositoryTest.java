package com.github.bettem.iris.infra.repository;

import com.github.bettem.iris.domain.repository.PasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;

@DisplayName("PasteRepository on SQLite")
class SqlitePasteRepositoryTest extends PasteRepositoryContract {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) throws IOException {
        var dir = Files.createTempDirectory("iris-sqlite-test");
        dir.toFile().deleteOnExit();
        registry.add("app.database.engine", () -> "sqlite");
        registry.add("app.database.data-dir", dir::toString);
    }

    @Override
    protected Class<? extends PasteRepository> expectedImplementation() {
        return SqlitePasteRepository.class;
    }
}
