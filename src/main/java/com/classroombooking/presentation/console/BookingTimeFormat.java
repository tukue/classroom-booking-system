package com.classroombooking.presentation.console;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.SignStyle;
import java.time.temporal.ChronoField;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Converts minute-precision Europe/Stockholm console times to/from timezone-aware booking times. */
final class BookingTimeFormat {
    private static final ZoneId FACILITY_ZONE = ZoneId.of("Europe/Stockholm");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter TIME_INPUT = new DateTimeFormatterBuilder()
            .appendValue(ChronoField.HOUR_OF_DAY, 1, 2, SignStyle.NOT_NEGATIVE)
            .appendPattern(":mm")
            .toFormatter(Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter INPUT_FORMAT = new DateTimeFormatterBuilder()
            .appendPattern("uuuu-MM-dd ")
            .append(TIME_INPUT)
            .toFormatter(Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private BookingTimeFormat() {
    }

    static OffsetDateTime parse(String input) {
        LocalDateTime localTime;
        try {
            localTime = LocalDateTime.parse(input == null ? "" : input.strip(), INPUT_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter date and time in Europe/Stockholm as YYYY-MM-DD HH:MM, for example 2026-12-01 9:00 or 2026-12-01 09:00.",
                    exception);
        }

        return resolve(localTime);
    }

    static LocalDate parseBookingDate(String input) {
        return parseBookingDate(input, Clock.system(FACILITY_ZONE));
    }

    static LocalDate parseBookingDate(String input, Clock clock) {
        String value = input == null ? "" : input.strip();
        if (value.equalsIgnoreCase("today")) {
            return LocalDate.now(clock.withZone(FACILITY_ZONE));
        }
        try {
            return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter today or a booking date as YYYY-MM-DD.", exception);
        }
    }

    static OffsetDateTime parseStartTime(LocalDate date, String input) {
        return resolve(date.atTime(parseTime(input, "start")));
    }

    static OffsetDateTime parseEndTime(String startInput, String endInput) {
        OffsetDateTime start = parse(startInput);
        OffsetDateTime end = resolve(start.toLocalDate().atTime(parseTime(endInput, "end")));
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Booking end must be after its start on the same day.");
        }
        return end;
    }

    private static LocalTime parseTime(String input, String label) {
        try {
            return LocalTime.parse(input == null ? "" : input.strip(), TIME_INPUT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter only the " + label
                    + " time as H:MM or HH:MM, for example 9:30.", exception);
        }
    }

    private static OffsetDateTime resolve(LocalDateTime localTime) {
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
