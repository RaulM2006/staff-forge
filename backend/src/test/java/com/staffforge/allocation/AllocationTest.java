package com.staffforge.allocation;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AllocationTest {

    @Test
    void shouldAllowZeroAndOneHundredPercent() {
        assertDoesNotThrow(() -> new Allocation(null, null, 0,
                LocalDate.of(2026, 1, 1), null));
        assertDoesNotThrow(() -> new Allocation(null, null, 100,
                LocalDate.of(2026, 1, 1), null));
    }

    @Test
    void shouldRejectPercentageOutsideZeroToOneHundred() {
        assertThrows(IllegalArgumentException.class, () -> new Allocation(null, null, -1,
                LocalDate.of(2026, 1, 1), null));
        assertThrows(IllegalArgumentException.class, () -> new Allocation(null, null, 101,
                LocalDate.of(2026, 1, 1), null));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        assertThrows(IllegalArgumentException.class, () -> new Allocation(null, null, 50,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
    }
}
