package com.expensetracker.service;

import com.expensetracker.TestData;
import com.expensetracker.dto.CategoryTotal;
import com.expensetracker.dto.DailyTotal;
import com.expensetracker.dto.DashboardCharts;
import com.expensetracker.dto.DashboardSummary;
import com.expensetracker.dto.TransactionItem;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Dashboard calculations, with the clock pinned to 15 Dec 2026 so month boundaries are predictable. */
@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final Long USER = 1L;
    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_31 = LocalDate.of(2026, 12, 31);
    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private IncomeRepository incomeRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(LocalDate.of(2026, 12, 15).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        dashboardService = new DashboardService(expenseRepository, incomeRepository, clock);
    }

    @Test
    void summaryCalculatesBalanceMonthlyFiguresAndTopCategory() {
        when(incomeRepository.sumByUser(USER)).thenReturn(new BigDecimal("200000.00"));
        when(expenseRepository.sumByUser(USER)).thenReturn(new BigDecimal("150000.00"));
        when(incomeRepository.sumByUserAndDateBetween(USER, DEC_1, DEC_31)).thenReturn(new BigDecimal("80000.00"));
        when(expenseRepository.sumByUserAndDateBetween(USER, DEC_1, DEC_31)).thenReturn(new BigDecimal("60000.00"));
        when(expenseRepository.sumByUserAndDateBetween(USER, NOV_1, NOV_30)).thenReturn(new BigDecimal("50000.00"));
        when(expenseRepository.sumByCategory(USER, DEC_1, DEC_31)).thenReturn(List.of(
                new CategoryTotal(1L, "Rent", "#14b8a6", new BigDecimal("30000.00")),
                new CategoryTotal(2L, "Food", "#f97316", new BigDecimal("20000.00")),
                new CategoryTotal(3L, "Bills", "#eab308", new BigDecimal("10000.00"))));
        when(expenseRepository.findTop5ByUserIdOrderByExpenseDateDescCreatedAtDesc(USER)).thenReturn(List.of());
        when(incomeRepository.findTop5ByUserIdOrderByIncomeDateDescCreatedAtDesc(USER)).thenReturn(List.of());

        DashboardSummary summary = dashboardService.getSummary(USER);

        assertThat(summary.balance()).isEqualByComparingTo("50000.00");
        assertThat(summary.monthBalance()).isEqualByComparingTo("20000.00");
        assertThat(summary.savingsRate()).isEqualByComparingTo("25.0");          // 20k of 80k kept
        assertThat(summary.expenseChangePercent()).isEqualByComparingTo("20.0"); // 50k -> 60k
        assertThat(summary.highestCategory().name()).isEqualTo("Rent");
        assertThat(summary.highestCategory().percentage()).isEqualByComparingTo("50.0");
        assertThat(summary.runnerUpCategories()).extracting(c -> c.name()).containsExactly("Food", "Bills");
        assertThat(summary.spentShare()).isEqualByComparingTo("75.0");
        assertThat(summary.monthLabel()).isEqualTo("December 2026");
    }

    @Test
    void summaryForNewUserHasZerosAndNoTopCategory() {
        when(incomeRepository.sumByUser(USER)).thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByUser(USER)).thenReturn(BigDecimal.ZERO);
        when(incomeRepository.sumByUserAndDateBetween(USER, DEC_1, DEC_31)).thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByUserAndDateBetween(USER, DEC_1, DEC_31)).thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByUserAndDateBetween(USER, NOV_1, NOV_30)).thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByCategory(USER, DEC_1, DEC_31)).thenReturn(List.of());
        when(expenseRepository.findTop5ByUserIdOrderByExpenseDateDescCreatedAtDesc(USER)).thenReturn(List.of());
        when(incomeRepository.findTop5ByUserIdOrderByIncomeDateDescCreatedAtDesc(USER)).thenReturn(List.of());

        DashboardSummary summary = dashboardService.getSummary(USER);

        assertThat(summary.balance()).isEqualByComparingTo("0");
        assertThat(summary.highestCategory()).isNull();
        assertThat(summary.savingsRate()).isNull();
        assertThat(summary.expenseChangePercent()).isNull();
        assertThat(summary.recentTransactions()).isEmpty();
    }

    @Test
    void recentTransactionsMergesExpensesAndIncomeNewestFirst() {
        User user = TestData.user(USER, "u@example.com");
        Category food = TestData.category(1L, "Food", CategoryType.EXPENSE, user);
        Category salary = TestData.category(2L, "Salary", CategoryType.INCOME, user);
        when(expenseRepository.findTop5ByUserIdOrderByExpenseDateDescCreatedAtDesc(USER)).thenReturn(List.of(
                TestData.expense(1L, "Dinner", "800.00", food, user, LocalDate.of(2026, 12, 14)),
                TestData.expense(2L, "Lunch", "300.00", food, user, LocalDate.of(2026, 12, 2))));
        when(incomeRepository.findTop5ByUserIdOrderByIncomeDateDescCreatedAtDesc(USER)).thenReturn(List.of(
                TestData.income(3L, "Salary", "85000.00", salary, user, LocalDate.of(2026, 12, 10))));

        List<TransactionItem> items = dashboardService.recentTransactions(USER);

        assertThat(items).extracting(TransactionItem::title).containsExactly("Dinner", "Salary", "Lunch");
        assertThat(items.get(1).isExpense()).isFalse();
    }

    @Test
    void chartsCoverSixMonthsIncludingEmptyOnes() {
        LocalDate trendFrom = LocalDate.of(2026, 7, 1);
        when(expenseRepository.sumByCategory(USER, DEC_1, DEC_31)).thenReturn(List.of());
        when(incomeRepository.sumByDay(USER, trendFrom, DEC_31))
                .thenReturn(List.of(new DailyTotal(LocalDate.of(2026, 7, 1), new BigDecimal("1000"))));
        when(expenseRepository.sumByDay(USER, trendFrom, DEC_31))
                .thenReturn(List.of(new DailyTotal(LocalDate.of(2026, 12, 5), new BigDecimal("400"))));

        DashboardCharts charts = dashboardService.getCharts(USER);

        assertThat(charts.monthlyTrend()).hasSize(6);
        assertThat(charts.monthlyTrend().get(0).label()).isEqualTo("Jul 2026");
        assertThat(charts.monthlyTrend().get(0).income()).isEqualByComparingTo("1000");
        assertThat(charts.monthlyTrend().get(3).income()).isEqualByComparingTo("0");
        assertThat(charts.monthlyTrend().get(5).expense()).isEqualByComparingTo("400");
    }
}
