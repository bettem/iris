package com.github.bettem.iris.cli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine.TypeConversionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExpiryConverter")
class ExpiryConverterTest {

    private final ExpiryConverter converter = new ExpiryConverter();

    @ParameterizedTest(name = "{0} -> {1} minutes")
    @CsvSource({"90, 90", "30m, 30", "2h, 120", "7d, 10080", "1w, 10080", "2H, 120", "' 15m ', 15"})
    @DisplayName("converts durations to minutes")
    void converts(String value, int minutes) {
        assertThat(converter.convert(value)).isEqualTo(minutes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "0h", "-1", "soon", "1.5h", "3y", "99999999999w"})
    @DisplayName("rejects invalid values")
    void rejects(String value) {
        assertThatThrownBy(() -> converter.convert(value)).isInstanceOf(TypeConversionException.class);
    }
}
