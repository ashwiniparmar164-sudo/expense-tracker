package com.expensetracker.service.analytics;

import com.expensetracker.dto.CategoryBreakdown;
import com.expensetracker.dto.CategoryTotal;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FinanceMathTest {

    @Test
    void savingsRateIsShareOfIncomeKept() {
        assertThat(FinanceMath.savingsRate(new BigDecimal("50000"), new BigDecimal("35000")))
                .isEqualByComparingTo("30.0");
    }

    @Test
    void savingsRateIsNegativeWhenOverspending() {
        assertThat(FinanceMath.savingsRate(new BigDecimal("1000"), new BigDecimal("1500")))
                .isEqualByComparingTo("-50.0");
    }

    @Test
    void percentageIsNullWhenDividingByZero() {
        assertThat(FinanceMath.savingsRate(BigDecimal.ZERO, new BigDecimal("100"))).isNull();
        assertThat(FinanceMath.changePercent(BigDecimal.ZERO, new BigDecimal("100"))).isNull();
    }

    @Test
    void changePercentComparesWithPrevious() {
        assertThat(FinanceMath.changePercent(new BigDecimal("1000"), new BigDecimal("1250"))).isEqualByComparingTo("25.0");
        assertThat(FinanceMath.changePercent(new BigDecimal("1000"), new BigDecimal("800"))).isEqualByComparingTo("-20.0");
    }

    @Test
    void breakdownAddsSharesOfTotal() {
        List<CategoryBreakdown> result = FinanceMath.breakdown(List.of(
                new CategoryTotal(1L, "Rent", "#000000", new BigDecimal("600")),
                new CategoryTotal(2L, "Food", "#111111", new BigDecimal("300")),
                new CategoryTotal(3L, "Bills", "#222222", new BigDecimal("100"))));

        assertThat(result).extracting(CategoryBreakdown::percentage)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("60.0"), new BigDecimal("30.0"), new BigDecimal("10.0"));
    }

    @Test
    void averageRoundsToTwoDecimals() {
        assertThat(FinanceMath.average(new BigDecimal("100"), 3)).isEqualByComparingTo("33.33");
        assertThat(FinanceMath.average(new BigDecimal("100"), 0)).isEqualByComparingTo("0");
    }
}
