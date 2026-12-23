package com.expensetracker.dto;

import java.math.BigDecimal;

/** Aggregation row: total amount for one category. Built by a JPQL constructor expression. */
public record CategoryTotal(Long categoryId, String name, String color, BigDecimal total) {
}
