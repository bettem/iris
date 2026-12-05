package com.github.bettem.iris.cli;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

final class Format {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss xxx");

    private Format() {
    }

    /** In the user's local time zone, whatever zone the server reported. */
    static String dateTime(ZonedDateTime value) {
        return value.withZoneSameInstant(ZoneId.systemDefault()).truncatedTo(ChronoUnit.SECONDS).format(DATE_TIME);
    }
}
