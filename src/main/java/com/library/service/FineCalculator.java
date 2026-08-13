package com.library.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Pure business logic for computing overdue fines. Kept separate from
 * LibraryService (and free of any JDBC/DAO dependency) so it is trivial
 * to unit test in isolation.
 */
public class FineCalculator {

    public static final double DEFAULT_RATE_PER_DAY = 5.0;

    private FineCalculator() {
        // utility class
    }

    /**
     * Calculates the fine owed for a book returned on {@code returnDate}
     * against a {@code dueDate}, using the default rate of Rs.5/day.
     * Returns 0 when the book was returned on or before the due date.
     */
    public static double calculate(LocalDate dueDate, LocalDate returnDate) {
        return calculate(dueDate, returnDate, DEFAULT_RATE_PER_DAY);
    }

    public static double calculate(LocalDate dueDate, LocalDate returnDate, double ratePerDay) {
        if (dueDate == null || returnDate == null) {
            throw new IllegalArgumentException("dueDate and returnDate must not be null");
        }
        long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (daysLate <= 0) {
            return 0.0;
        }
        return daysLate * ratePerDay;
    }
}
