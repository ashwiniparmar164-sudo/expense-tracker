package com.expensetracker.dto;

/**
 * How a report groups transactions over time.
 * Each period has a default look-back window and a maximum number of buckets
 * so a single request can never ask for an unbounded amount of data.
 */
public enum ReportPeriod {
    DAILY("Daily", 30, 366),
    WEEKLY("Weekly", 12 * 7, 104 * 7),
    MONTHLY("Monthly", 365, 10 * 366),
    YEARLY("Yearly", 5 * 365, 50 * 366);

    private final String label;
    private final int defaultRangeDays;
    private final int maxRangeDays;

    ReportPeriod(String label, int defaultRangeDays, int maxRangeDays) {
        this.label = label;
        this.defaultRangeDays = defaultRangeDays;
        this.maxRangeDays = maxRangeDays;
    }

    public String getLabel() {
        return label;
    }

    public int getDefaultRangeDays() {
        return defaultRangeDays;
    }

    public int getMaxRangeDays() {
        return maxRangeDays;
    }
}
