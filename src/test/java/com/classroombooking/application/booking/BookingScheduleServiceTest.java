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
        Booking laterBooking = booking(3, ROOM, CUSTOMER, "2026-12-01T10:30:00Z");
        Booking secondTiedBooking = booking(2, ROOM, CUSTOMER, "2026-12-01T11:00:00+02:00");
        Booking firstTiedBooking = booking(1, ROOM, CUSTOMER, "2026-12-01T09:00:00Z");
        List<Booking> unordered = new ArrayList<>(List.of(laterBooking, secondTiedBooking, firstTiedBooking));
        MemorySchedule repository = new MemorySchedule(unordered);
        BookingScheduleService service = service(repository);

        List<Booking> result = service.allUpcoming();

        assertEquals(List.of(firstTiedBooking, secondTiedBooking, laterBooking), result);
        assertEquals(List.of(NOW), repository.cutoffs);
        assertEquals(List.of(laterBooking, secondTiedBooking, firstTiedBooking), unordered);
        assertThrows(UnsupportedOperationException.class, () -> result.add(laterBooking));
    }

    @Test
    void filtersRoomAndCustomerIndependentlyAndSortsEachSchedule() {
        Booking classroomBooking = booking(1, ROOM, UUID.randomUUID(), "2026-12-01T09:00:00Z");
        Booking customerBooking = booking(2, UUID.randomUUID(), CUSTOMER, "2026-12-01T09:30:00Z");
        Booking matchingBooking = booking(3, ROOM, CUSTOMER, "2026-12-01T12:00:00Z");
        Booking otherBooking = booking(4, UUID.randomUUID(), UUID.randomUUID(), "2026-12-01T10:00:00Z");
        MemorySchedule repository = new MemorySchedule(
                List.of(matchingBooking, otherBooking, customerBooking, classroomBooking));
        BookingScheduleService service = service(repository);

        assertEquals(List.of(classroomBooking, matchingBooking), service.upcomingByClassroom(ROOM));
        assertEquals(List.of(customerBooking, matchingBooking), service.upcomingByCustomer(CUSTOMER));
        assertEquals(List.of("classroom:" + ROOM, "customer:" + CUSTOMER), repository.calls);
        assertEquals(List.of(NOW, NOW), repository.cutoffs);
        assertEquals(List.of(), service.upcomingByClassroom(UUID.randomUUID()));
        assertEquals(List.of(), service.upcomingByCustomer(UUID.randomUUID()));
        assertThrows(NullPointerException.class, () -> service.upcomingByClassroom(null));
        assertThrows(NullPointerException.class, () -> service.upcomingByCustomer(null));
    }

    @Test
    void returnsEmptySchedulesWhenThereAreNoUpcomingBookings() {
        BookingScheduleService service = service(new MemorySchedule(List.of()));

        assertEquals(List.of(), service.allUpcoming());
        assertEquals(List.of(), service.upcomingByClassroom(ROOM));
        assertEquals(List.of(), service.upcomingByCustomer(CUSTOMER));
    }

    @Test
    void enforcesInclusiveCutoffWithStreamsForAllAndScopedResults() {
        Booking justBefore = booking(1, ROOM, CUSTOMER, "2026-12-01T08:59:59.999999Z");
        Booking atCutoff = booking(2, ROOM, CUSTOMER, "2026-12-01T10:00:00+01:00");
        BookingScheduleService service = service(new MemorySchedule(List.of(justBefore, atCutoff)));

        assertEquals(List.of(atCutoff), service.allUpcoming());
        assertEquals(List.of(atCutoff), service.upcomingByClassroom(ROOM));
        assertEquals(List.of(atCutoff), service.upcomingByCustomer(CUSTOMER));
    }

    /** Returns deliberately unordered candidates so the service must enforce its cutoff/order. */
    private static final class MemorySchedule implements BookingScheduleRepository {
        private final List<Booking> rows;
        private final List<String> calls = new ArrayList<>();
        private final List<OffsetDateTime> cutoffs = new ArrayList<>();

        private MemorySchedule(List<Booking> rows) {
            this.rows = rows;
        }

        @Override
        public List<Booking> findAllUpcoming(OffsetDateTime from) {
            calls.add("all");
            cutoffs.add(from);
            return rows;
        }

        @Override
        public List<Booking> findUpcomingByClassroom(UUID classroomId, OffsetDateTime from) {
            calls.add("classroom:" + classroomId);
            cutoffs.add(from);
            return rows.stream().filter(booking -> booking.classroomId().equals(classroomId)).toList();
        }

        @Override
        public List<Booking> findUpcomingByCustomer(UUID customerId, OffsetDateTime from) {
            calls.add("customer:" + customerId);
            cutoffs.add(from);
            return rows.stream().filter(booking -> booking.customerId().equals(customerId)).toList();
        }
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
