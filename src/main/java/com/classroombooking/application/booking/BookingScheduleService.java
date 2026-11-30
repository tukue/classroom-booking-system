package com.classroombooking.application.booking;

import com.classroombooking.domain.model.Booking;
import com.classroombooking.domain.repository.BookingScheduleRepository;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates scoped schedule reads and enforces the cutoff and chronological order. */
public final class BookingScheduleService {
    // Compare instants so equivalent offsets have the same chronological position.
    private static final Comparator<Booking> START_ORDER = Comparator
            .comparing((Booking booking) -> booking.startsAt().toInstant())
            .thenComparing(booking -> booking.id().toString());

    private final BookingScheduleRepository bookings;
    private final Clock clock;

    public BookingScheduleService(BookingScheduleRepository bookings, Clock clock) {
        this.bookings = Objects.requireNonNull(bookings);
        this.clock = Objects.requireNonNull(clock);
    }

    public List<Booking> allUpcoming() {
        OffsetDateTime from = OffsetDateTime.now(clock);
        return upcoming(bookings.findAllUpcoming(from), from);
    }

    public List<Booking> upcomingByClassroom(UUID classroomId) {
        Objects.requireNonNull(classroomId, "classroomId");
        OffsetDateTime from = OffsetDateTime.now(clock);
        return upcoming(bookings.findUpcomingByClassroom(classroomId, from), from);
    }

    public List<Booking> upcomingByCustomer(UUID customerId) {
        Objects.requireNonNull(customerId, "customerId");
        OffsetDateTime from = OffsetDateTime.now(clock);
        return upcoming(bookings.findUpcomingByCustomer(customerId, from), from);
    }

    private List<Booking> upcoming(List<Booking> candidates, OffsetDateTime from) {
        // SQL narrows time/scope; streams enforce the inclusive cutoff and presentation order.
        return candidates.stream()
                .filter(booking -> !booking.startsAt().isBefore(from))
                .sorted(START_ORDER)
                .toList();
    }
}
