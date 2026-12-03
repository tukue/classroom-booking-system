package com.classroombooking.domain.repository;

import com.classroombooking.domain.model.Booking;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Reads bookings starting at or after the cutoff, restricted to the requested scope.
 * Results need not be ordered; the all-upcoming query intentionally spans all rooms/customers.
 */
public interface BookingScheduleRepository {
    List<Booking> findAllUpcoming(OffsetDateTime from);

    List<Booking> findUpcomingByClassroom(UUID classroomId, OffsetDateTime from);

    List<Booking> findUpcomingByCustomer(UUID customerId, OffsetDateTime from);
}
