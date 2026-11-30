package com.classroombooking.presentation.console;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Converts minute-precision Europe/Stockholm console times to/from timezone-aware booking times. */
final class BookingTimeFormat {
    private static final ZoneId FACILITY_ZONE = ZoneId.of("Europe/Stockholm");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private BookingTimeFormat() {
    }

    static OffsetDateTime parse(String input) {
        LocalDateTime localTime;
        try {
            localTime = LocalDateTime.parse(input == null ? "" : input.strip(), FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter date and time in Europe/Stockholm as YYYY-MM-DD HH:MM, for example 2026-12-01 09:00.",
                    exception);
        }

        // Avoid Java's default adjustment of missing/repeated times when the clocks change.
        var offsets = FACILITY_ZONE.getRules().getValidOffsets(localTime);
        if (offsets.isEmpty()) {
            throw new IllegalArgumentException(
                    "This time does not exist when the clocks move forward. Choose another time.");
        }
        if (offsets.size() > 1) {
            throw new IllegalArgumentException(
                    "This time occurs twice when the clocks move back. Choose another time.");
        }
        return localTime.atOffset(offsets.getFirst());
    }

    static String format(OffsetDateTime time) {
        return FORMAT.format(time.atZoneSameInstant(FACILITY_ZONE));
    }
}
