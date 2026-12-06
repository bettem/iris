package com.github.bettem.iris.cli;

import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.TypeConversionException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Parses {@code --expires} into minutes: a plain number of minutes ({@code 90}) or a number with a unit,
 * {@code m}, {@code h}, {@code d} or {@code w} ({@code 30m}, {@code 2h}, {@code 7d}, {@code 1w}).
 */
public class ExpiryConverter implements ITypeConverter<Integer> {

    private static final Pattern FORMAT = Pattern.compile("(\\d+)\\s*([mhdw]?)");

    @Override
    public Integer convert(String value) {
        var matcher = FORMAT.matcher(value.strip().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new TypeConversionException(
                    "'%s' is not a valid expiry: use minutes (90) or a unit, e.g. 30m, 2h, 7d, 1w".formatted(value));
        }
        long amount = Long.parseLong(matcher.group(1));
        long minutes = switch (matcher.group(2)) {
            case "h" -> amount * 60;
            case "d" -> amount * 60 * 24;
            case "w" -> amount * 60 * 24 * 7;
            default -> amount;
        };
        if (minutes <= 0) {
            throw new TypeConversionException("Expiry must be at least 1 minute");
        }
        if (minutes > Integer.MAX_VALUE) {
            throw new TypeConversionException("'%s' is too long".formatted(value));
        }
        return (int) minutes;
    }
}
