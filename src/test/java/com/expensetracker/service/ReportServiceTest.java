package com.expensetracker.service;

import com.expensetracker.dto.CategoryTotal;
import com.expensetracker.dto.DailyTotal;
import com.expensetracker.dto.ReportPeriod;
import com.expensetracker.dto.ReportResponse;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final Long USER = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);   // a Wednesday

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private IncomeRepository incomeRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        reportService = new ReportService(expenseRepository, incomeRepository, clock);
    }

    @ParameterizedTest(name = "{0} defaults start on {1}")
    @CsvSource({
            "DAILY,   2026-11-24",   // last 30 days
            "WEEKLY,  2026-10-05",   // Monday, 12 weeks incl. current
            "MONTHLY, 2026-01-01",   // last 12 months
            "YEARLY,  2022-01-01"    // last 5 years
    })
    void defaultRanges(ReportPeriod period, LocalDate expectedStart) {
        assertThat(ReportService.defaultStart(period, TODAY)).isEqualTo(expectedStart);
    }

    @Test
    void monthlyReportCalculatesTotalsSeriesAndBreakdown() {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(incomeRepository.sumByUserAndDateBetween(USER, from, to)).thenReturn(new BigDecimal("90000"));
        when(expenseRepository.sumByUserAndDateBetween(USER, from, to)).thenReturn(new BigDecimal("67500"));
        when(incomeRepository.sumByDay(USER, from, to)).thenReturn(List.of(
                new DailyTotal(LocalDate.of(2026, 10, 1), new BigDecimal("30000")),
                new DailyTotal(LocalDate.of(2026, 11, 1), new BigDecimal("30000")),
                new DailyTotal(LocalDate.of(2026, 12, 1), new BigDecimal("30000"))));
        when(expenseRepository.sumByDay(USER, from, to)).thenReturn(List.of(
                new DailyTotal(LocalDate.of(2026, 11, 20), new BigDecimal("67500"))));
        when(expenseRepository.sumByCategory(USER, from, to)).thenReturn(List.of(
                new CategoryTotal(1L, "Rent", "#000000", new BigDecimal("67500"))));
        when(incomeRepository.sumByCategory(USER, from, to)).thenReturn(List.of());
        when(expenseRepository.findTop5ByUserIdAndExpenseDateBetweenOrderByAmountDesc(USER, from, to)).thenReturn(List.of());
        when(expenseRepository.countByUserIdAndExpenseDateBetween(USER, from, to)).thenReturn(1L);
        when(incomeRepository.countByUserIdAndIncomeDateBetween(USER, from, to)).thenReturn(3L);

        ReportResponse report = reportService.generate(USER, ReportPeriod.MONTHLY, from, to);

        assertThat(report.net()).isEqualByComparingTo("22500");
        assertThat(report.savingsRate()).isEqualByComparingTo("25.0");
        assertThat(report.averageDailyExpense()).isEqualByComparingTo("733.70");  // 67500 / 92 days
        assertThat(report.series()).extracting(p -> p.label()).containsExactly("Oct 2026", "Nov 2026", "Dec 2026");
        assertThat(report.series().get(1).expense()).isEqualByComparingTo("67500");
        assertThat(report.expenseByCategory().get(0).percentage()).isEqualByComparingTo("100.0");
        assertThat(report.incomeCount()).isEqualTo(3);
    }

    @Test
    void rejectsStartAfterEnd() {
        assertThatThrownBy(() -> reportService.generate(USER, ReportPeriod.DAILY, TODAY, TODAY.minusDays(1)))
                .isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(expenseRepository, incomeRepository);
    }

    @Test
    void rejectsRangeTooLongForPeriod() {
        assertThatThrownBy(() -> reportService.generate(USER, ReportPeriod.DAILY, TODAY.minusYears(3), TODAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("too long");
    }
}
