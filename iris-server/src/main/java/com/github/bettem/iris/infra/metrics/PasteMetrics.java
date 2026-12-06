package com.github.bettem.iris.infra.metrics;

import com.github.bettem.iris.domain.repository.PasteRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PasteMetrics {

    private final PasteRepository pasteRepository;

    private final MeterRegistry meterRegistry;

    @PostConstruct
    public void registerMetrics() {
        Gauge.builder("pastes.total", pasteRepository, PasteRepository::count)
                .register(meterRegistry);
    }
}