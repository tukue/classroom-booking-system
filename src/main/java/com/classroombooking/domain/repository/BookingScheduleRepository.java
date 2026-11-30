package com.classroombooking.domain.repository;

import com.classroombooking.domain.model.Booking;

import java.time.OffsetDateTime;
import java.util.List;

/** Reads bookings starting at or after the cutoff; results need not be ordered. */
public interface BookingScheduleRepository {
    List<Booking> findAllUpcoming(OffsetDateTime from);
}
