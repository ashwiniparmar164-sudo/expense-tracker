package com.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Aggregation row: total amount for one calendar day. */
public record DailyTotal(LocalDate date, BigDecimal total) {
}
