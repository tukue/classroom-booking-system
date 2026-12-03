package com.classroombooking.presentation.console;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingTimeFormatTest {
    @Test
    void explicitTodayUsesStockholmDateEvenWhenUtcDateDiffers() {
        var clock = java.time.Clock.fixed(java.time.Instant.parse("2026-12-02T23:30:00Z"),
                java.time.ZoneOffset.UTC);
        for (String input : java.util.List.of("today", " TODAY ")) {
            assertEquals(java.time.LocalDate.of(2026, 12, 3),
                    BookingTimeFormat.parseBookingDate(input, clock));
        }
        assertEquals(java.time.LocalDate.of(2027, 1, 5),
                BookingTimeFormat.parseBookingDate("2027-01-05", clock));
    }

    @Test
    void bookingDateRequiresExplicitTodayOrAValidDate() {
        for (String input : Arrays.asList(null, "", "9:00", "today 9:00", "2026-02-29", "03/12/2026")) {
            assertThrows(IllegalArgumentException.class,
                    () -> BookingTimeFormat.parseBookingDate(input), String.valueOf(input));
        }
    }

    @Test
    void endTimeUsesStartDateAndAcceptsSingleDigitHours() {
        assertEquals(OffsetDateTime.parse("2026-12-03T09:30+01:00"),
                BookingTimeFormat.parseEndTime("2026-12-03 9:00", "9:30"));
        assertEquals(OffsetDateTime.parse("2026-07-01T11:30+02:00"),
                BookingTimeFormat.parseEndTime("2026-07-01 09:00", " 11:30 "));
    }

    @Test
    void endTimeRejectsDatesOvernightAndEqualOrEarlierTimes() {
        for (String end : Arrays.asList(null, "", "2026-12-04 11:00", "9:00", "8:59", "0:30", "24:00", "11:3", "11:30:00")) {
            assertThrows(IllegalArgumentException.class,
                    () -> BookingTimeFormat.parseEndTime("2026-12-03 9:00", end), String.valueOf(end));
        }
        assertThrows(IllegalArgumentException.class,
                () -> BookingTimeFormat.parseEndTime("2026-03-29 1:00", "2:30"));
        assertThrows(IllegalArgumentException.class,
                () -> BookingTimeFormat.parseEndTime("2026-10-25 1:00", "2:30"));
    }

    @Test
    void acceptsSingleDigitHoursAndKeepsPaddedDisplay() {
        for (String time : java.util.List.of("9:00", "9:30", "0:05")) {
            OffsetDateTime parsed = BookingTimeFormat.parse("2026-12-03 " + time);
            String padded = "2026-12-03 0" + time;
            assertEquals(BookingTimeFormat.parse(padded), parsed);
            assertEquals(padded, BookingTimeFormat.format(parsed));
        }
    }

    @Test
    void flexibleHoursStillRejectMalformedOrOutOfRangeTimes() {
        for (String time : java.util.List.of("009:00", "9:0", "+9:00", "-9:00", "9:60", "24:00", "9:00:00")) {
            assertThrows(IllegalArgumentException.class,
                    () -> BookingTimeFormat.parse("2026-12-03 " + time), time);
        }
        assertThrows(IllegalArgumentException.class, () -> BookingTimeFormat.parse("2026-03-29 2:30"));
        assertThrows(IllegalArgumentException.class, () -> BookingTimeFormat.parse("2026-10-25 2:30"));
    }

    @Test
    void parsesStockholmWinterAndSummerTimesWithoutSeconds() {
        assertEquals(OffsetDateTime.parse("2026-12-01T09:00+01:00"),
                BookingTimeFormat.parse("2026-12-01 09:00"));
        assertEquals(OffsetDateTime.parse("2026-07-01T09:30+02:00"),
                BookingTimeFormat.parse(" 2026-07-01 09:30 "));
    }

    @Test
    void acceptsValidLeapDaysAndRejectsInvalidDatesOrInputFormats() {
        assertEquals(OffsetDateTime.parse("2028-02-29T09:00+01:00"),
                BookingTimeFormat.parse("2028-02-29 09:00"));
        for (String input : Arrays.asList(null, "", "2026-02-29 09:00", "2026-04-31 09:00",
                "2026-12-01 24:00", "2026-12-01 09:60", "2026-12-01 09:00:00",
                "2026-12-01T09:00+01:00", "01/12/2026 09:00")) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> BookingTimeFormat.parse(input));
            assertTrue(error.getMessage().contains("YYYY-MM-DD HH:MM"));
        }
    }

    @Test
    void rejectsMissingAndRepeatedTimesDuringDaylightSavingChanges() {
        IllegalArgumentException missingTime = assertThrows(IllegalArgumentException.class,
                () -> BookingTimeFormat.parse("2026-03-29 02:30"));
        assertTrue(missingTime.getMessage().contains("does not exist"));

        IllegalArgumentException repeatedTime = assertThrows(IllegalArgumentException.class,
                () -> BookingTimeFormat.parse("2026-10-25 02:30"));
        assertTrue(repeatedTime.getMessage().contains("occurs twice"));
    }

    @Test
    void convertsValidTimesOnEachSideOfClockChangesToTheirActualInstants() {
        OffsetDateTime beforeSpringChange = BookingTimeFormat.parse("2026-03-29 01:30");
        OffsetDateTime afterSpringChange = BookingTimeFormat.parse("2026-03-29 03:30");
        assertEquals(1, java.time.Duration.between(beforeSpringChange, afterSpringChange).toHours());

        OffsetDateTime beforeAutumnChange = BookingTimeFormat.parse("2026-10-25 01:30");
        OffsetDateTime afterAutumnChange = BookingTimeFormat.parse("2026-10-25 03:30");
        assertEquals(3, java.time.Duration.between(beforeAutumnChange, afterAutumnChange).toHours());
    }

    @Test
    void displaysStoredInstantsInStockholmTimeWithMinutePrecision() {
        assertEquals("2026-12-01 09:00",
                BookingTimeFormat.format(OffsetDateTime.parse("2026-12-01T08:00:30Z")));
        assertEquals("2026-07-01 09:30",
                BookingTimeFormat.format(OffsetDateTime.parse("2026-07-01T07:30Z")));
    }
}
