package com.classroombooking.application.booking;

import com.classroombooking.domain.model.Booking;
import com.classroombooking.domain.repository.BookingScheduleRepository;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/** Filters the upcoming schedule by room/customer and orders it chronologically. */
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
        return upcoming(booking -> true);
    }

    public List<Booking> upcomingByClassroom(UUID classroomId) {
        Objects.requireNonNull(classroomId, "classroomId");
        return upcoming(booking -> booking.classroomId().equals(classroomId));
    }

    public List<Booking> upcomingByCustomer(UUID customerId) {
        Objects.requireNonNull(customerId, "customerId");
        return upcoming(booking -> booking.customerId().equals(customerId));
    }

    private List<Booking> upcoming(Predicate<Booking> scope) {
        // SQL bounds retrieval to future starts; streams apply the selected scope and ordering.
        return bookings.findAllUpcoming(OffsetDateTime.now(clock)).stream()
                .filter(scope)
                .sorted(START_ORDER)
                .toList();
    }
}
