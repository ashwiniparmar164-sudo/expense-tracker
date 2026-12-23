package com.expensetracker.service.analytics;

import com.expensetracker.dto.CategoryBreakdown;
import com.expensetracker.dto.CategoryTotal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Small, pure calculations shared by the dashboard and the reports. */
public final class FinanceMath {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private FinanceMath() {
    }

    /** part / whole * 100, rounded to one decimal place. Returns null when whole is zero (undefined). */
    public static BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() == 0) {
            return null;
        }
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }

    /** Share of income that was kept: (income - expense) / income * 100. Can be negative when overspending. */
    public static BigDecimal savingsRate(BigDecimal income, BigDecimal expense) {
        return percentage(income.subtract(expense), income);
    }

    /** Percentage change from previous to current, e.g. 1000 -> 1250 = +25.0. Null when previous is zero. */
    public static BigDecimal changePercent(BigDecimal previous, BigDecimal current) {
        return percentage(current.subtract(previous), previous);
    }

    /** Adds each category's share of the total. */
    public static List<CategoryBreakdown> breakdown(List<CategoryTotal> totals) {
        BigDecimal sum = totals.stream().map(CategoryTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return totals.stream()
                .map(t -> new CategoryBreakdown(t.name(), t.color(), t.total(),
                        sum.signum() == 0 ? BigDecimal.ZERO : percentage(t.total(), sum)))
                .toList();
    }

    public static BigDecimal average(BigDecimal total, long count) {
        if (count <= 0) {
            return BigDecimal.ZERO;
        }
        return total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
