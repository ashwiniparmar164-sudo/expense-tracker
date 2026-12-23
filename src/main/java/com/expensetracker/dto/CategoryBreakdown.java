package com.expensetracker.dto;

import java.math.BigDecimal;

/** A category's total and its share of the overall total, as a percentage. */
public record CategoryBreakdown(String name, String color, BigDecimal total, BigDecimal percentage) {
}
