package com.expensetracker.service;

import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.dto.PeriodTotal;
import com.expensetracker.dto.ReportPeriod;
import com.expensetracker.dto.ReportResponse;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.service.analytics.FinanceMath;
import com.expensetracker.service.analytics.PeriodBuckets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/** Daily, weekly, monthly and yearly reports over any date range. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final Clock clock;

    public ReportService(ExpenseRepository expenseRepository, IncomeRepository incomeRepository, Clock clock) {
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.clock = clock;
    }

    /**
     * @param period grouping; defaults to MONTHLY
     * @param from   start of the range (inclusive); defaults to a sensible window for the period
     * @param to     end of the range (inclusive); defaults to today
     */
    public ReportResponse generate(Long userId, ReportPeriod period, LocalDate from, LocalDate to) {
        ReportPeriod effectivePeriod = period == null ? ReportPeriod.MONTHLY : period;
        LocalDate end = to == null ? LocalDate.now(clock) : to;
        LocalDate start = from == null ? defaultStart(effectivePeriod, end) : from;
        validateRange(effectivePeriod, start, end);

        BigDecimal totalIncome = incomeRepository.sumByUserAndDateBetween(userId, start, end);
        BigDecimal totalExpense = expenseRepository.sumByUserAndDateBetween(userId, start, end);
        long days = ChronoUnit.DAYS.between(start, end) + 1;

        List<PeriodTotal> series = PeriodBuckets.aggregate(
                PeriodBuckets.build(effectivePeriod, start, end),
                incomeRepository.sumByDay(userId, start, end),
                expenseRepository.sumByDay(userId, start, end));

        List<ExpenseResponse> topExpenses = expenseRepository
                .findTop5ByUserIdAndExpenseDateBetweenOrderByAmountDesc(userId, start, end)
                .stream().map(ExpenseResponse::from).toList();

        return new ReportResponse(
                effectivePeriod,
                start,
                end,
                totalIncome,
                totalExpense,
                totalIncome.subtract(totalExpense),
                FinanceMath.savingsRate(totalIncome, totalExpense),
                FinanceMath.average(totalExpense, days),
                expenseRepository.countByUserIdAndExpenseDateBetween(userId, start, end),
                incomeRepository.countByUserIdAndIncomeDateBetween(userId, start, end),
                series,
                FinanceMath.breakdown(expenseRepository.sumByCategory(userId, start, end)),
                FinanceMath.breakdown(incomeRepository.sumByCategory(userId, start, end)),
                topExpenses);
    }

    /** Default windows: last 30 days, last 12 weeks, last 12 months, last 5 years. */
    static LocalDate defaultStart(ReportPeriod period, LocalDate end) {
        return switch (period) {
            case DAILY -> end.minusDays(29);
            case WEEKLY -> end.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11);
            case MONTHLY -> end.withDayOfMonth(1).minusMonths(11);
            case YEARLY -> end.withDayOfYear(1).minusYears(4);
        };
    }

    private static void validateRange(ReportPeriod period, LocalDate start, LocalDate end) {
        if (start.isAfter(end)) {
            throw new BusinessRuleException("from", "The start date must be on or before the end date");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > period.getMaxRangeDays()) {
            throw new BusinessRuleException("from", "That range is too long for a " + period.getLabel().toLowerCase()
                    + " report. Choose a shorter range or a larger grouping.");
        }
    }
}
