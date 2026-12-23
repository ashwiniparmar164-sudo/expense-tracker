package com.expensetracker.dto;

import java.util.List;

/**
 * Data for the two dashboard charts.
 *
 * @param expenseDistribution this month's spending per category (doughnut chart)
 * @param monthlyTrend        income and expense for each of the last six months (bar chart)
 */
public record DashboardCharts(
        String distributionLabel,
        List<CategoryBreakdown> expenseDistribution,
        List<PeriodTotal> monthlyTrend) {
}
