package com.classroombooking.application.roomsearch;

import com.classroombooking.application.equipment.EquipmentNotRegisteredException;
import com.classroombooking.domain.model.Equipment;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoomRequirementsFactoryTest {
    private final Equipment projector = new Equipment(UUID.randomUUID(), "PROJECTOR");
    private final Equipment whiteboard = new Equipment(UUID.randomUUID(), "WHITEBOARD");
    private final RoomRequirementsFactory factory = new RoomRequirementsFactory(
            () -> List.of(projector, whiteboard));

    @Test
    void resolvesLowercaseAndMixedCaseNamesToCatalogEquipment() {
        for (String input : List.of("projector, whiteboard", "  PrOjEcToR , WhItEbOaRd  ")) {
            assertEquals(Set.of(projector, whiteboard),
                    factory.create(12, input, false).requiredEquipment());
        }
    }

    @Test
    void repeatedNamesReferToOneEquipmentRequirement() {
        assertEquals(Set.of(projector),
                factory.create(12, "projector, PROJECTOR, Projector", false).requiredEquipment());
    }

    @Test
    void optionalEquipmentCanBeOmitted() {
        assertEquals(Set.of(), factory.create(12, null, false).requiredEquipment());
        assertEquals(Set.of(), factory.create(12, "   ", false).requiredEquipment());
    }

    @Test
    void rejectsUnknownEquipmentInsteadOfDroppingRequirement() {
        EquipmentNotRegisteredException error = assertThrows(EquipmentNotRegisteredException.class,
                () -> factory.create(12, "projector, microphone", false));
        assertEquals("Equipment not registered", error.getMessage());
    }

    @Test
    void emptyEquipmentCatalogReportsEquipmentNotRegistered() {
        RoomRequirementsFactory emptyCatalog = new RoomRequirementsFactory(List::of);
        var error = assertThrows(EquipmentNotRegisteredException.class,
                () -> emptyCatalog.create(12, "projector", false));
        assertEquals("Equipment not registered", error.getMessage());
    }

    @Test
    void rejectsCatalogNamesThatAreAmbiguousIgnoringCase() {
        Equipment duplicate = new Equipment(UUID.randomUUID(), "projector");
        RoomRequirementsFactory ambiguous = new RoomRequirementsFactory(
                () -> List.of(projector, duplicate));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ambiguous.create(12, "Projector", false));
        assertEquals("Equipment name is ambiguous: Projector", error.getMessage());
    }
}
