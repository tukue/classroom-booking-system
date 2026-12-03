package com.classroombooking.presentation.console;

import com.classroombooking.domain.model.Classroom;
import com.classroombooking.domain.model.Customer;

import java.util.EnumMap;
import java.util.Map;

/** Keeps an unsaved console booking draft while the user moves between prompts. */
final class BookingFlow {
    private enum Step {
        CUSTOMER(""),
        NAME("Booking user name"),
        EMAIL("Booking user email"),
        DATE("Booking date (today or YYYY-MM-DD, Europe/Stockholm)"),
        START("Start time (Europe/Stockholm, H:MM or HH:MM)"),
        END("End time (same day, H:MM or HH:MM)"),
        CAPACITY("Required capacity"),
        EQUIPMENT("Required equipment (comma-separated, case-insensitive, optional)"),
        ACCESSIBILITY("Accessibility required? (yes/no)"),
        ROOM(""),
        COMMENTS("Optional comments (press Enter for none)");

        private final String prompt;

        Step(String prompt) {
            this.prompt = prompt;
        }
    }

    private final CustomerController customers;
    private final RoomSearchController rooms;
    private final BookingController bookings;
    private final ConsoleView view;
    private final Map<Step, String> answers = new EnumMap<>(Step.class);
    private Customer customer;
    private Classroom classroom;
    private Step step = Step.CUSTOMER;
    private boolean revisingTimes;

    BookingFlow(CustomerController customers, RoomSearchController rooms,
                BookingController bookings, ConsoleView view) {
        this.customers = customers;
        this.rooms = rooms;
        this.bookings = bookings;
        this.view = view;
    }

    void run() {
        var registered = customers.findAllCustomers();
        if (registered.isEmpty()) {
            view.showError("Register a customer before creating a booking.");
            return;
        }
        view.showMessage("Booking navigation: back returns to the previous step; cancel returns to the menu.");
        view.showMessage("When revisiting a field, Enter keeps its previous answer. Use - to clear equipment or comments.");
        while (true) {
            if (step == Step.CUSTOMER) {
                var input = view.selectBookingCustomerInput(registered);
                if (input.action() != ConsoleInput.Action.ANSWER) {
                    cancel();
                    return;
                }
                customer = input.value();
                next();
                continue;
            }
            if (step == Step.ROOM) {
                var available = rooms.findAvailableRooms(startDateTime(), endDateTime(),
                        Integer.parseInt(answers.get(Step.CAPACITY).strip()), answers.get(Step.EQUIPMENT),
                        view.parseYesNo(answers.get(Step.ACCESSIBILITY)));
                if (available.isEmpty()) {
                    view.showMessage("No available classrooms match those requirements.");
                    if (!reviseUnavailableBooking()) {
                        return;
                    }
                    continue;
                }
                var input = view.selectClassroomInput(available);
                if (input.action() == ConsoleInput.Action.CANCEL) {
                    cancel();
                    return;
                }
                if (input.action() == ConsoleInput.Action.BACK) {
                    previous();
                    continue;
                }
                classroom = input.value();
                next();
                continue;
            }
            if (step == Step.EQUIPMENT) {
                view.showEquipmentOptions(rooms.findAllEquipment());
            }
            String prompt = step == Step.END
                    ? "End time (same day " + answers.get(Step.DATE)
                    + ", H:MM or HH:MM)" : step.prompt;
            if (answers.containsKey(step)) {
                prompt += " [previous: " + answers.get(step) + "; Enter to keep]";
            }
            var input = view.readBookingInput(prompt);
            if (input.action() == ConsoleInput.Action.CANCEL) {
                cancel();
                return;
            }
            if (input.action() == ConsoleInput.Action.BACK) {
                previous();
                continue;
            }
            String value = input.value();
            if (value.isBlank() && answers.containsKey(step)) {
                value = answers.get(step);
            }
            if ((step == Step.EQUIPMENT || step == Step.COMMENTS) && value.strip().equals("-")) {
                value = "";
            }
            try {
                if (step == Step.DATE) {
                    value = BookingTimeFormat.parseBookingDate(value).toString();
                }
                validate(value);
            } catch (IllegalArgumentException exception) {
                view.showError(exception.getMessage());
                continue;
            }
            answers.put(step, value);
            if (step == Step.DATE) {
                view.showMessage("Booking date: " + value);
            }
            if (step == Step.COMMENTS) {
                var booking = bookings.createBooking(customer.id().toString(), answers.get(Step.NAME),
                        answers.get(Step.EMAIL), classroom.id().toString(), startDateTime(),
                        endDateTime(), Integer.parseInt(answers.get(Step.CAPACITY).strip()),
                        answers.get(Step.EQUIPMENT), view.parseYesNo(answers.get(Step.ACCESSIBILITY)), value);
                view.showBookingConfirmation(booking, customer, classroom);
                view.readText("Press Enter to return to the menu: ");
                return;
            }
            next();
        }
    }

    private void validate(String value) {
        switch (step) {
            case NAME, EMAIL -> {
                if (value.isBlank()) {
                    throw new IllegalArgumentException(step.prompt + " must not be blank.");
                }
            }
            case START -> BookingTimeFormat.parseStartTime(
                    java.time.LocalDate.parse(answers.get(Step.DATE)), value);
            case END -> BookingTimeFormat.parseEndTime(startDateTime(), value);
            case CAPACITY -> {
                try {
                    if (Integer.parseInt(value.strip()) <= 0) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException("Required capacity must be a positive whole number.");
                }
            }
            case EQUIPMENT -> rooms.validateEquipment(value);
            case ACCESSIBILITY -> view.parseYesNo(value);
            default -> { }
        }
    }

    private String startDateTime() {
        return BookingTimeFormat.format(BookingTimeFormat.parseStartTime(
                java.time.LocalDate.parse(answers.get(Step.DATE)), answers.get(Step.START)));
    }

    private String endDateTime() {
        return BookingTimeFormat.format(BookingTimeFormat.parseEndTime(
                startDateTime(), answers.get(Step.END)));
    }

    private boolean reviseUnavailableBooking() {
        view.showMessage("1. Change date or time");
        view.showMessage("2. Change room requirements");
        view.showMessage("0. Cancel booking");
        while (true) {
            var input = view.readBookingInput("Choose an option (0 to cancel)");
            if (input.action() == ConsoleInput.Action.CANCEL
                    || (input.action() == ConsoleInput.Action.ANSWER && input.value().strip().equals("0"))) {
                cancel();
                return false;
            }
            if (input.action() == ConsoleInput.Action.BACK) {
                previous();
                return true;
            }
            switch (input.value().strip()) {
                case "1" -> {
                    revisingTimes = true;
                    step = Step.DATE;
                    return true;
                }
                case "2" -> {
                    step = Step.CAPACITY;
                    return true;
                }
                default -> view.showError("Choose 1 to change date/time, 2 to change requirements, or 0 to cancel.");
            }
        }
    }

    private void next() {
        if (step == Step.END && revisingTimes) {
            revisingTimes = false;
            step = Step.ROOM;
            return;
        }
        step = Step.values()[step.ordinal() + 1];
    }

    private void previous() {
        step = Step.values()[step.ordinal() - 1];
    }

    private void cancel() {
        view.showMessage("Booking cancelled. No booking was saved.");
    }
}
