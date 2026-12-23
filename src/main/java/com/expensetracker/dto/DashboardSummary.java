package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Everything the dashboard cards show. All values are calculated from the database.
 *
 * @param highestCategory the category with the most spending this month, or null if nothing was spent
 * @param runnerUpCategories the next few categories by spending this month
 * @param savingsRate     percentage of this month's income that was not spent (null when there was no income)
 */
public record DashboardSummary(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal balance,
        BigDecimal monthIncome,
        BigDecimal monthExpenses,
        BigDecimal monthBalance,
        BigDecimal savingsRate,
        BigDecimal expenseChangePercent,
        CategoryBreakdown highestCategory,
        List<CategoryBreakdown> runnerUpCategories,
        String monthLabel,
        List<TransactionItem> recentTransactions) {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** Share of this month's income already spent, clamped to 0..100 for the progress bar. Null without income. */
    public BigDecimal spentShare() {
        if (savingsRate == null) {
            return null;
        }
        BigDecimal spent = HUNDRED.subtract(savingsRate);
        return spent.max(BigDecimal.ZERO).min(HUNDRED);
    }

    public boolean isOverspent() {
        return savingsRate != null && savingsRate.signum() < 0;
    }

    /** Absolute size of the month-over-month change, for display next to an up/down arrow. */
    public BigDecimal expenseChangeAbs() {
        return expenseChangePercent == null ? null : expenseChangePercent.abs();
    }
}
