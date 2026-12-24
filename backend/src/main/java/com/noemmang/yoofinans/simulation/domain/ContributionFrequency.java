package com.noemmang.yoofinans.simulation.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;

// Cada cuánto se aporta en una simulación; la compra es en la primera sesión de cada periodo de calendario
public enum ContributionFrequency {
    DAILY, WEEKLY, MONTHLY, QUARTERLY, ANNUAL;

    // Primer día del periodo al que pertenece la fecha; dos sesiones con el mismo día son del mismo periodo
    LocalDate periodStart(LocalDate date) {
        return switch (this) {
            case DAILY -> date;
            case WEEKLY -> date.with(DayOfWeek.MONDAY);
            case MONTHLY -> date.withDayOfMonth(1);
            case QUARTERLY -> LocalDate.of(date.getYear(), date.getMonth().firstMonthOfQuarter(), 1);
            case ANNUAL -> date.withDayOfYear(1);
        };
    }
}
