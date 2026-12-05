package com.github.bettem.iris.infra.repository;

import com.github.bettem.iris.domain.repository.PasteRepository;
import org.junit.jupiter.api.DisplayName;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DisplayName("PasteRepository on H2")
class H2PasteRepositoryTest extends PasteRepositoryContract {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("app.database.engine", () -> "h2");
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:iris-test;DB_CLOSE_DELAY=-1");
    }

    @Override
    protected Class<? extends PasteRepository> expectedImplementation() {
        return H2PasteRepository.class;
    }
}
