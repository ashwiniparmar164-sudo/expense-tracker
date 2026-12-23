package com.expensetracker.service.analytics;

import com.expensetracker.dto.DailyTotal;
import com.expensetracker.dto.PeriodTotal;
import com.expensetracker.dto.ReportPeriod;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Groups daily totals into days, weeks, months or years.
 * <p>
 * The database only ever does a simple "GROUP BY date", which works the same on
 * MySQL and H2. The calendar logic (ISO weeks, month lengths, empty periods) lives
 * here in plain Java, where it is easy to unit test.
 */
public final class PeriodBuckets {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH);

    public record Bucket(String label, LocalDate start, LocalDate end) {
    }

    private PeriodBuckets() {
    }

    /** Consecutive buckets covering [from, to]. The first and last bucket are clipped to the range. */
    public static List<Bucket> build(ReportPeriod period, LocalDate from, LocalDate to) {
        List<Bucket> buckets = new ArrayList<>();
        LocalDate cursor = alignToPeriodStart(period, from);
        while (!cursor.isAfter(to)) {
            LocalDate next = advance(period, cursor);
            LocalDate start = cursor.isBefore(from) ? from : cursor;
            LocalDate end = next.minusDays(1).isAfter(to) ? to : next.minusDays(1);
            buckets.add(new Bucket(label(period, cursor), start, end));
            cursor = next;
        }
        return buckets;
    }

    /** Adds every daily total into its bucket. Buckets with no transactions get zero, so charts have no gaps. */
    public static List<PeriodTotal> aggregate(List<Bucket> buckets, List<DailyTotal> income, List<DailyTotal> expense) {
        TreeMap<LocalDate, Integer> indexByStart = new TreeMap<>();
        for (int i = 0; i < buckets.size(); i++) {
            indexByStart.put(buckets.get(i).start(), i);
        }
        BigDecimal[] incomeSums = zeros(buckets.size());
        BigDecimal[] expenseSums = zeros(buckets.size());
        addInto(incomeSums, income, indexByStart, buckets);
        addInto(expenseSums, expense, indexByStart, buckets);

        List<PeriodTotal> totals = new ArrayList<>(buckets.size());
        for (int i = 0; i < buckets.size(); i++) {
            Bucket b = buckets.get(i);
            totals.add(new PeriodTotal(b.label(), b.start(), b.end(), incomeSums[i], expenseSums[i]));
        }
        return totals;
    }

    private static void addInto(BigDecimal[] sums, List<DailyTotal> dailyTotals,
                                TreeMap<LocalDate, Integer> indexByStart, List<Bucket> buckets) {
        for (DailyTotal daily : dailyTotals) {
            Map.Entry<LocalDate, Integer> entry = indexByStart.floorEntry(daily.date());
            if (entry == null) {
                continue; // before the first bucket
            }
            int index = entry.getValue();
            if (daily.date().isAfter(buckets.get(index).end())) {
                continue; // after the last bucket
            }
            sums[index] = sums[index].add(daily.total());
        }
    }

    private static BigDecimal[] zeros(int size) {
        BigDecimal[] values = new BigDecimal[size];
        java.util.Arrays.fill(values, BigDecimal.ZERO);
        return values;
    }

    static LocalDate alignToPeriodStart(ReportPeriod period, LocalDate date) {
        return switch (period) {
            case DAILY -> date;
            case WEEKLY -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTHLY -> date.withDayOfMonth(1);
            case YEARLY -> date.withDayOfYear(1);
        };
    }

    private static LocalDate advance(ReportPeriod period, LocalDate periodStart) {
        return switch (period) {
            case DAILY -> periodStart.plusDays(1);
            case WEEKLY -> periodStart.plusWeeks(1);
            case MONTHLY -> periodStart.plusMonths(1);
            case YEARLY -> periodStart.plusYears(1);
        };
    }

    private static String label(ReportPeriod period, LocalDate periodStart) {
        return switch (period) {
            case DAILY -> DAY.format(periodStart);
            case WEEKLY -> "Wk " + DAY.format(periodStart);
            case MONTHLY -> MONTH.format(periodStart);
            case YEARLY -> YEAR.format(periodStart);
        };
    }
}
