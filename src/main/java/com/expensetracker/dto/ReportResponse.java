package com.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A full report for one date range.
 *
 * @param savingsRate        net / income as a percentage, null when there was no income
 * @param averageDailyExpense total expense divided by the number of days in the range
 */
public record ReportResponse(
        ReportPeriod period,
        LocalDate from,
        LocalDate to,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal net,
        BigDecimal savingsRate,
        BigDecimal averageDailyExpense,
        long expenseCount,
        long incomeCount,
        List<PeriodTotal> series,
        List<CategoryBreakdown> expenseByCategory,
        List<CategoryBreakdown> incomeByCategory,
        List<ExpenseResponse> topExpenses) {
}
