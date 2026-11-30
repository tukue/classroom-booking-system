package com.classroombooking.application.booking;

import com.classroombooking.domain.model.Booking;
import com.classroombooking.domain.repository.BookingScheduleRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingScheduleServiceTest {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-01T09:00:00Z");
    private static final UUID ROOM = UUID.randomUUID();
    private static final UUID CUSTOMER = UUID.randomUUID();

    @Test
    void ordersByInstantWithStableTiesWithoutChangingRepositoryResults() {
        Booking later = booking(3, ROOM, CUSTOMER, "2026-12-01T10:30:00Z");
        Booking tieLast = booking(2, ROOM, CUSTOMER, "2026-12-01T11:00:00+02:00");
        Booking tieFirst = booking(1, ROOM, CUSTOMER, "2026-12-01T09:00:00Z");
        List<Booking> unordered = new ArrayList<>(List.of(later, tieLast, tieFirst));
        List<OffsetDateTime> cutoffs = new ArrayList<>();
        BookingScheduleService service = service(from -> {
            cutoffs.add(from);
            return unordered;
        });

        List<Booking> result = service.allUpcoming();

        assertEquals(List.of(tieFirst, tieLast, later), result);
        assertEquals(List.of(NOW), cutoffs);
        assertEquals(List.of(later, tieLast, tieFirst), unordered);
        assertThrows(UnsupportedOperationException.class, () -> result.add(later));
    }

    @Test
    void filtersRoomAndCustomerIndependentlyAndSortsEachSchedule() {
        Booking roomOnly = booking(1, ROOM, UUID.randomUUID(), "2026-12-01T09:00:00Z");
        Booking customerOnly = booking(2, UUID.randomUUID(), CUSTOMER, "2026-12-01T09:30:00Z");
        Booking both = booking(3, ROOM, CUSTOMER, "2026-12-01T12:00:00Z");
        Booking unrelated = booking(4, UUID.randomUUID(), UUID.randomUUID(), "2026-12-01T10:00:00Z");
        BookingScheduleService service = service(from -> List.of(both, unrelated, customerOnly, roomOnly));

        assertEquals(List.of(roomOnly, both), service.upcomingByClassroom(ROOM));
        assertEquals(List.of(customerOnly, both), service.upcomingByCustomer(CUSTOMER));
        assertEquals(List.of(), service.upcomingByClassroom(UUID.randomUUID()));
        assertEquals(List.of(), service.upcomingByCustomer(UUID.randomUUID()));
        assertThrows(NullPointerException.class, () -> service.upcomingByClassroom(null));
        assertThrows(NullPointerException.class, () -> service.upcomingByCustomer(null));
    }

    @Test
    void returnsEmptySchedulesWhenThereAreNoUpcomingBookings() {
        BookingScheduleService service = service(from -> List.of());

        assertEquals(List.of(), service.allUpcoming());
        assertEquals(List.of(), service.upcomingByClassroom(ROOM));
        assertEquals(List.of(), service.upcomingByCustomer(CUSTOMER));
    }

    private BookingScheduleService service(BookingScheduleRepository repository) {
        return new BookingScheduleService(repository, Clock.fixed(NOW.toInstant(), ZoneOffset.UTC));
    }

    private Booking booking(int id, UUID room, UUID customer, String start) {
        OffsetDateTime startsAt = OffsetDateTime.parse(start);
        return new Booking(new UUID(0, id), customer, UUID.randomUUID(), room,
                startsAt, startsAt.plusHours(1), null);
    }
}
