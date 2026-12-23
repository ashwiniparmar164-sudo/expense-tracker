package com.expensetracker.service;

import com.expensetracker.dto.CategoryBreakdown;
import com.expensetracker.dto.DashboardCharts;
import com.expensetracker.dto.DashboardSummary;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.dto.IncomeResponse;
import com.expensetracker.dto.PeriodTotal;
import com.expensetracker.dto.ReportPeriod;
import com.expensetracker.dto.TransactionItem;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.service.analytics.FinanceMath;
import com.expensetracker.service.analytics.PeriodBuckets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Calculates the dashboard figures with aggregate queries, never by loading every row. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    static final int RECENT_TRANSACTIONS = 6;
    static final int TREND_MONTHS = 6;
    static final int RUNNER_UP_CATEGORIES = 3;

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final Clock clock;

    public DashboardService(ExpenseRepository expenseRepository, IncomeRepository incomeRepository, Clock clock) {
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.clock = clock;
    }

    public DashboardSummary getSummary(Long userId) {
        YearMonth thisMonth = YearMonth.now(clock);
        YearMonth lastMonth = thisMonth.minusMonths(1);

        BigDecimal totalIncome = incomeRepository.sumByUser(userId);
        BigDecimal totalExpenses = expenseRepository.sumByUser(userId);

        BigDecimal monthIncome = incomeRepository.sumByUserAndDateBetween(userId, thisMonth.atDay(1), thisMonth.atEndOfMonth());
        BigDecimal monthExpenses = expenseRepository.sumByUserAndDateBetween(userId, thisMonth.atDay(1), thisMonth.atEndOfMonth());
        BigDecimal lastMonthExpenses = expenseRepository.sumByUserAndDateBetween(userId, lastMonth.atDay(1), lastMonth.atEndOfMonth());

        List<CategoryBreakdown> distribution = FinanceMath.breakdown(
                expenseRepository.sumByCategory(userId, thisMonth.atDay(1), thisMonth.atEndOfMonth()));
        CategoryBreakdown highest = distribution.isEmpty() ? null : distribution.get(0);
        List<CategoryBreakdown> runnersUp = distribution.stream().skip(1).limit(RUNNER_UP_CATEGORIES).toList();

        return new DashboardSummary(
                totalIncome,
                totalExpenses,
                totalIncome.subtract(totalExpenses),
                monthIncome,
                monthExpenses,
                monthIncome.subtract(monthExpenses),
                FinanceMath.savingsRate(monthIncome, monthExpenses),
                FinanceMath.changePercent(lastMonthExpenses, monthExpenses),
                highest,
                runnersUp,
                MONTH_LABEL.format(thisMonth),
                recentTransactions(userId));
    }

    public DashboardCharts getCharts(Long userId) {
        YearMonth thisMonth = YearMonth.now(clock);
        LocalDate trendFrom = thisMonth.minusMonths(TREND_MONTHS - 1L).atDay(1);
        LocalDate trendTo = thisMonth.atEndOfMonth();

        List<CategoryBreakdown> distribution = FinanceMath.breakdown(
                expenseRepository.sumByCategory(userId, thisMonth.atDay(1), trendTo));

        List<PeriodTotal> trend = PeriodBuckets.aggregate(
                PeriodBuckets.build(ReportPeriod.MONTHLY, trendFrom, trendTo),
                incomeRepository.sumByDay(userId, trendFrom, trendTo),
                expenseRepository.sumByDay(userId, trendFrom, trendTo));

        return new DashboardCharts(MONTH_LABEL.format(thisMonth), distribution, trend);
    }

    /** Merges the latest expenses and income into one feed, newest first. */
    List<TransactionItem> recentTransactions(Long userId) {
        Stream<TransactionItem> expenses = expenseRepository.findTop5ByUserIdOrderByExpenseDateDescCreatedAtDesc(userId)
                .stream().map(ExpenseResponse::from).map(TransactionItem::of);
        Stream<TransactionItem> incomes = incomeRepository.findTop5ByUserIdOrderByIncomeDateDescCreatedAtDesc(userId)
                .stream().map(IncomeResponse::from).map(TransactionItem::of);
        return Stream.concat(expenses, incomes)
                .sorted(Comparator.comparing(TransactionItem::date)
                        .thenComparing(TransactionItem::createdAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .limit(RECENT_TRANSACTIONS)
                .toList();
    }
}
