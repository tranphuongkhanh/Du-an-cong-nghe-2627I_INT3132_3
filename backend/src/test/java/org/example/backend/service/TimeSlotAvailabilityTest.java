package org.example.backend.service;

import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.repository.TimeSlotRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TimeSlotAvailabilityTest {
    private final TimeSlotRepository slots = mock(TimeSlotRepository.class);
    private final TimeSlotAvailability availability = new TimeSlotAvailability(slots);

    @Test
    void cancellingOrMovingAnAppointmentOnADayOffClosesItsSlot() {
        var slot = TimeSlot.builder().id(1L).status(TimeSlotStatus.HELD).build();
        when(slots.isOnDayOff(1L)).thenReturn(true);

        availability.release(slot);

        assertEquals(TimeSlotStatus.CLOSED, slot.getStatus());
    }

    @Test
    void rejectsAnAvailableSlotLeftOverOnADayOff() {
        var slot = TimeSlot.builder().id(1L).status(TimeSlotStatus.AVAILABLE).build();
        when(slots.isOnDayOff(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> availability.requireWorkingDay(slot));
    }

    @Test
    void releasingASlotOnAWorkingDayAllowsBookingAgain() {
        var slot = TimeSlot.builder().id(1L).status(TimeSlotStatus.BOOKED).build();

        availability.release(slot);

        assertEquals(TimeSlotStatus.AVAILABLE, slot.getStatus());
        assertDoesNotThrow(() -> availability.requireWorkingDay(slot));
    }
}
