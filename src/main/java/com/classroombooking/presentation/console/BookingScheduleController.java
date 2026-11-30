package com.classroombooking.presentation.console;

import com.classroombooking.domain.model.Booking;
import com.classroombooking.application.booking.BookingScheduleService;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates read-only booking schedule requests from the console. */
public final class BookingScheduleController {
    private final BookingScheduleService schedules;

    public BookingScheduleController(BookingScheduleService schedules) {
        this.schedules = Objects.requireNonNull(schedules);
    }

    public List<Booking> allUpcoming() {
        return schedules.allUpcoming();
    }

    public List<Booking> upcomingByClassroom(UUID classroomId) {
        return schedules.upcomingByClassroom(classroomId);
    }

    public List<Booking> upcomingByCustomer(UUID customerId) {
        return schedules.upcomingByCustomer(customerId);
    }
}
