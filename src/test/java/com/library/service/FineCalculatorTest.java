package com.library.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FineCalculatorTest {

    @Test
    void noFineWhenReturnedOnDueDate() {
        LocalDate due = LocalDate.of(2026, 1, 15);
        assertEquals(0.0, FineCalculator.calculate(due, due));
    }

    @Test
    void noFineWhenReturnedEarly() {
        LocalDate due = LocalDate.of(2026, 1, 15);
        LocalDate returned = LocalDate.of(2026, 1, 10);
        assertEquals(0.0, FineCalculator.calculate(due, returned));
    }

    @Test
    void chargesDefaultRatePerLateDay() {
        LocalDate due = LocalDate.of(2026, 1, 15);
        LocalDate returned = LocalDate.of(2026, 1, 19); // 4 days late
        assertEquals(4 * FineCalculator.DEFAULT_RATE_PER_DAY, FineCalculator.calculate(due, returned));
    }

    @Test
    void supportsCustomDailyRate() {
        LocalDate due = LocalDate.of(2026, 1, 15);
        LocalDate returned = LocalDate.of(2026, 1, 18); // 3 days late
        assertEquals(30.0, FineCalculator.calculate(due, returned, 10.0));
    }

    @Test
    void rejectsNullDates() {
        assertThrows(IllegalArgumentException.class,
                () -> FineCalculator.calculate(null, LocalDate.now()));
        assertThrows(IllegalArgumentException.class,
                () -> FineCalculator.calculate(LocalDate.now(), null));
    }
}
