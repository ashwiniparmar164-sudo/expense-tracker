package com.expensetracker.service.analytics;

import com.expensetracker.dto.DailyTotal;
import com.expensetracker.dto.PeriodTotal;
import com.expensetracker.dto.ReportPeriod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PeriodBucketsTest {

    @Test
    @DisplayName("Daily buckets: one per day, inclusive of both ends")
    void dailyBuckets() {
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.DAILY,
                LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 2));

        assertThat(buckets).extracting(PeriodBuckets.Bucket::label)
                .containsExactly("30 Mar", "31 Mar", "01 Apr", "02 Apr");
    }

    @Test
    @DisplayName("Weekly buckets start on Monday and are clipped to the requested range")
    void weeklyBucketsAreClipped() {
        // 2026-12-02 is a Wednesday, 2026-12-16 is a Wednesday
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.WEEKLY,
                LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 16));

        assertThat(buckets).hasSize(3);
        assertThat(buckets.get(0).label()).isEqualTo("Wk 30 Nov");
        assertThat(buckets.get(0).start()).isEqualTo(LocalDate.of(2026, 12, 2));   // clipped
        assertThat(buckets.get(0).end()).isEqualTo(LocalDate.of(2026, 12, 6));     // Sunday
        assertThat(buckets.get(2).start()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(buckets.get(2).end()).isEqualTo(LocalDate.of(2026, 12, 16));    // clipped
    }

    @Test
    @DisplayName("Monthly buckets handle month lengths and leap years")
    void monthlyBuckets() {
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.MONTHLY,
                LocalDate.of(2028, 1, 15), LocalDate.of(2028, 3, 10));

        assertThat(buckets).extracting(PeriodBuckets.Bucket::label)
                .containsExactly("Jan 2028", "Feb 2028", "Mar 2028");
        assertThat(buckets.get(1).end()).isEqualTo(LocalDate.of(2028, 2, 29));
    }

    @Test
    void yearlyBuckets() {
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.YEARLY,
                LocalDate.of(2024, 6, 1), LocalDate.of(2026, 2, 1));

        assertThat(buckets).extracting(PeriodBuckets.Bucket::label).containsExactly("2024", "2025", "2026");
    }

    @Test
    @DisplayName("Aggregation sums days into their bucket and fills empty buckets with zero")
    void aggregateSumsAndZeroFills() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 3, 31);
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.MONTHLY, from, to);

        List<DailyTotal> income = List.of(new DailyTotal(LocalDate.of(2026, 1, 1), new BigDecimal("50000.00")));
        List<DailyTotal> expense = List.of(
                new DailyTotal(LocalDate.of(2026, 1, 5), new BigDecimal("100.50")),
                new DailyTotal(LocalDate.of(2026, 1, 31), new BigDecimal("200.25")),
                new DailyTotal(LocalDate.of(2026, 3, 15), new BigDecimal("999.00")));

        List<PeriodTotal> totals = PeriodBuckets.aggregate(buckets, income, expense);

        assertThat(totals).hasSize(3);
        assertThat(totals.get(0).income()).isEqualByComparingTo("50000.00");
        assertThat(totals.get(0).expense()).isEqualByComparingTo("300.75");
        assertThat(totals.get(1).income()).isEqualByComparingTo("0");     // February: no data
        assertThat(totals.get(1).expense()).isEqualByComparingTo("0");
        assertThat(totals.get(2).expense()).isEqualByComparingTo("999.00");
        assertThat(totals.get(0).net()).isEqualByComparingTo("49699.25");
    }

    @Test
    @DisplayName("Totals outside the range are ignored")
    void aggregateIgnoresOutOfRange() {
        List<PeriodBuckets.Bucket> buckets = PeriodBuckets.build(ReportPeriod.DAILY,
                LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 11));
        List<DailyTotal> expense = List.of(
                new DailyTotal(LocalDate.of(2026, 5, 9), BigDecimal.TEN),
                new DailyTotal(LocalDate.of(2026, 5, 12), BigDecimal.TEN));

        List<PeriodTotal> totals = PeriodBuckets.aggregate(buckets, List.of(), expense);

        assertThat(totals).allSatisfy(t -> assertThat(t.expense()).isEqualByComparingTo("0"));
    }
}
