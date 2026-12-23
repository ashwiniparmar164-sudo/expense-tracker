package com.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Income and expense totals for one time bucket (a day, week, month or year). */
public record PeriodTotal(
        String label,
        LocalDate start,
        LocalDate end,
        BigDecimal income,
        BigDecimal expense) {

    public BigDecimal net() {
        return income.subtract(expense);
    }
}
