package com.classroombooking.presentation.console;

import com.classroombooking.domain.model.Booking;
import com.classroombooking.domain.model.Classroom;
import com.classroombooking.domain.model.Customer;
import com.classroombooking.domain.model.Equipment;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;
import java.util.UUID;
import java.util.stream.Collectors;

/** Handles console prompts and output without applying domain or persistence rules. */
public final class ConsoleView {
    private final Scanner scanner;
    private final PrintStream output;

    public ConsoleView(InputStream input, PrintStream output) {
        this.scanner = new Scanner(Objects.requireNonNull(input), StandardCharsets.UTF_8);
        this.output = Objects.requireNonNull(output);
    }

    public int readMenuChoice() {
        return readMenuChoice(true, true, false, false);
    }

    int readMenuChoice(boolean classroomsEnabled, boolean roomSearchEnabled,
                       boolean bookingSchedulesEnabled, boolean bookingCreationEnabled) {
        output.println("\nClassroom Rental App");
        output.println("1. Register customer");
        output.println("2. List customers");
        if (classroomsEnabled) {
            output.println("3. List classrooms");
            output.println("4. Create classroom");
            output.println("5. Update classroom");
            output.println("6. Delete classroom");
        }
        if (roomSearchEnabled) {
            output.println("7. Search available classrooms");
        }
        if (classroomsEnabled && bookingSchedulesEnabled) {
            output.println("8. View upcoming bookings by classroom");
        }
        if (bookingSchedulesEnabled) {
            output.println("9. View upcoming bookings by customer");
            output.println("10. View all upcoming bookings");
        }
        if (bookingCreationEnabled) {
            output.println("11. Create booking");
        }
        output.println("0. Exit");
        return readInteger("Choose an option: ");
    }

    public int readCustomerType() {
        output.println("1. Company");
        output.println("2. Individual");
        return readInteger("Customer type: ");
    }

    public int readInteger(String prompt) {
        String value = readText(prompt);
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    public String readText(String prompt) {
        output.print(prompt);
        output.flush();
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }

    UUID readClassroomId() {
        return readId("Classroom", "classroom");
    }

    ConsoleInput<String> readBookingInput(String prompt) {
        String value = readText(prompt + " (back / cancel): ");
        if (value == null || value.strip().equalsIgnoreCase("cancel")) {
            return ConsoleInput.cancel();
        }
        if (value.strip().equalsIgnoreCase("back")) {
            return ConsoleInput.back();
        }
        return ConsoleInput.answer(value);
    }

    Classroom selectClassroom(List<Classroom> classrooms) {
        return selectClassroomInput(classrooms).value();
    }

    ConsoleInput<Classroom> selectClassroomInput(List<Classroom> classrooms) {
        if (classrooms.isEmpty()) {
            showMessage("No classrooms available to select.");
            return ConsoleInput.cancel();
        }
        for (int i = 0; i < classrooms.size(); i++) {
            Classroom room = classrooms.get(i);
            output.printf("%d. %s | capacity: %d | accessible: %s | equipment: %s%n",
                    i + 1, room.name(), room.seatingCapacity(), room.accessible() ? "yes" : "no",
                    equipmentNames(room.equipment()));
        }
        while (true) {
            ConsoleInput<String> input = readBookingInput("Select classroom (0 to cancel)");
            if (input.action() == ConsoleInput.Action.BACK) {
                return ConsoleInput.back();
            }
            if (input.action() == ConsoleInput.Action.CANCEL || input.value().strip().equals("0")) {
                return ConsoleInput.cancel();
            }
            try {
                int choice = Integer.parseInt(input.value().strip());
                if (choice >= 1 && choice <= classrooms.size()) {
                    return ConsoleInput.answer(classrooms.get(choice - 1));
                }
            } catch (NumberFormatException ignored) {
                // The same selection prompt handles malformed and out-of-range numbers.
            }
            showError("Choose one of the listed classrooms.");
        }
    }

    Customer selectBookingCustomer(List<Customer> customers) {
        return selectBookingCustomerInput(customers).value();
    }

    ConsoleInput<Customer> selectBookingCustomerInput(List<Customer> customers) {
        while (true) {
            ConsoleInput<String> query = readBookingInput("Customer name or email (0 to cancel)");
            if (query.action() == ConsoleInput.Action.BACK) {
                return ConsoleInput.back();
            }
            if (query.action() == ConsoleInput.Action.CANCEL || query.value().strip().equals("0")) {
                return ConsoleInput.cancel();
            }
            if (query.value().isBlank()) {
                showError("Enter a customer name or email.");
                continue;
            }
            String search = query.value().strip().toLowerCase(Locale.ROOT);
            List<Customer> matches = customers.stream()
                    .filter(customer -> customer.email().equalsIgnoreCase(search)
                            || customer.name().toLowerCase(Locale.ROOT).contains(search))
                    .toList();
            if (matches.isEmpty()) {
                showMessage("No matching customers. Try another name or email, back, or cancel.");
                continue;
            }
            Customer selected;
            if (matches.size() == 1) {
                selected = matches.getFirst();
            } else {
                for (int i = 0; i < matches.size(); i++) {
                    Customer customer = matches.get(i);
                    output.printf("%d. %s | %s%n", i + 1, customer.name(), customer.email());
                }
                ConsoleInput<Customer> selection = selectCustomerMatch(matches);
                if (selection.action() == ConsoleInput.Action.BACK) {
                    continue;
                }
                if (selection.action() == ConsoleInput.Action.CANCEL) {
                    return selection;
                }
                selected = selection.value();
            }
            showMessage("Selected customer: " + selected.name() + " | " + selected.email());
            return ConsoleInput.answer(selected);
        }
    }

    private ConsoleInput<Customer> selectCustomerMatch(List<Customer> matches) {
        while (true) {
            ConsoleInput<String> input = readBookingInput("Select customer (0 to cancel)");
            if (input.action() == ConsoleInput.Action.BACK) {
                return ConsoleInput.back();
            }
            if (input.action() == ConsoleInput.Action.CANCEL || input.value().strip().equals("0")) {
                return ConsoleInput.cancel();
            }
            try {
                int choice = Integer.parseInt(input.value().strip());
                if (choice >= 1 && choice <= matches.size()) {
                    return ConsoleInput.answer(matches.get(choice - 1));
                }
            } catch (NumberFormatException ignored) {
                // Retry the selection without losing the search results.
            }
            showError("Choose one of the listed customers.");
        }
    }

    UUID readCustomerId() {
        return readId("Customer", "customer");
    }

    private UUID readId(String label, String entity) {
        String id = readText(label + " ID: ");
        if (id == null) {
            return null;
        }
        try {
            return UUID.fromString(id.strip());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Enter a valid " + entity + " ID.", exception);
        }
    }

    ClassroomDetails readClassroomDetails(List<Equipment> equipmentCatalog) {
        String name = readText("Classroom name: ");
        String capacity = readText("Seating capacity: ");
        String equipment = readText("Equipment (comma-separated, blank for none). Available: "
                + equipmentNames(equipmentCatalog) + ". Enter equipment: ");
        String accessibility = readText("Accessible? (yes/no): ");
        if (name == null || capacity == null || equipment == null || accessibility == null) {
            return null;
        }
        int seatingCapacity;
        try {
            seatingCapacity = Integer.parseInt(capacity.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Seating capacity must be a whole number.", exception);
        }
        List<String> selectedEquipment = equipment.isBlank()
                ? List.of() : List.of(equipment.split(",", -1));
        return new ClassroomDetails(name, seatingCapacity, selectedEquipment, parseYesNo(accessibility));
    }

    boolean readYesNo(String prompt) {
        return parseYesNo(readText(prompt));
    }

    boolean parseYesNo(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Enter yes or no for accessibility.");
        }
        return switch (value.strip().toLowerCase(Locale.ROOT)) {
            case "yes", "y" -> true;
            case "no", "n" -> false;
            default -> throw new IllegalArgumentException("Enter yes or no for accessibility.");
        };
    }

    void showBookingConfirmation(Booking booking, Customer customer, Classroom classroom) {
        showMessage("\nBooking confirmation");
        showMessage("Booking created successfully.");
        showMessage("Booking reference: " + booking.id());
        showMessage("Customer: " + customer.name() + " | " + customer.email());
        showMessage("Classroom: " + classroom.name());
        showMessage("Start: " + BookingTimeFormat.format(booking.startsAt()));
        showMessage("End: " + BookingTimeFormat.format(booking.endsAt()));
        showMessage("Timezone: Europe/Stockholm");
        if (booking.comments() != null && !booking.comments().isBlank()) {
            showMessage("Comments: " + booking.comments());
        }
    }

    void showBookings(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            showMessage("No upcoming bookings found.");
            return;
        }
        showMessage("Upcoming bookings (Europe/Stockholm)");
        for (Booking booking : bookings) {
            output.printf("%s to %s | Classroom: %s | Customer: %s | Booking: %s%n",
                    BookingTimeFormat.format(booking.startsAt()), BookingTimeFormat.format(booking.endsAt()),
                    booking.classroomId(), booking.customerId(), booking.id());
            if (booking.comments() != null && !booking.comments().isBlank()) {
                output.println(booking.comments());
            }
        }
    }

    void showClassrooms(List<Classroom> classrooms) {
        if (classrooms.isEmpty()) {
            output.println("No classrooms found.");
            return;
        }
        for (Classroom room : classrooms) {
            output.printf("%s | %s | %d seats | Accessible: %s | Equipment: %s%n",
                    room.id(), room.name(), room.seatingCapacity(), room.accessible() ? "yes" : "no",
                    equipmentNames(room.equipment()));
        }
    }

    public void showCustomers(List<Customer> customers) {
        if (customers.isEmpty()) {
            output.println("No customers registered.");
            return;
        }
        customers.forEach(customer -> output.printf("%s | %s | %s%n",
                customer.id(), customer.name(), customer.email()));
    }

    void showEquipmentOptions(List<Equipment> equipment) {
        output.println("Available equipment: " + equipmentNames(equipment));
    }

    void showAvailableClassrooms(List<Classroom> classrooms) {
        if (classrooms.isEmpty()) {
            output.println("No available classrooms match those requirements.");
            return;
        }
        classrooms.forEach(classroom -> output.printf(
                "%s | %s | capacity: %d | accessible: %s | equipment: %s%n",
                classroom.id(), classroom.name(), classroom.seatingCapacity(),
                classroom.accessible() ? "yes" : "no", equipmentNames(classroom.equipment())));
    }

    public void showMessage(String message) {
        output.println(message);
    }

    public void showError(String message) {
        output.println("Error: " + message);
    }

    private String equipmentNames(Collection<Equipment> equipment) {
        return equipment.isEmpty() ? "none" : equipment.stream().map(Equipment::name)
                .sorted().collect(Collectors.joining(", "));
    }

    record ClassroomDetails(String name, int capacity, List<String> equipment, boolean accessible) {
    }
}
