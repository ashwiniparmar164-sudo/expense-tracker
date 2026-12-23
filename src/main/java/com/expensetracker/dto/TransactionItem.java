package com.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row of the merged "recent transactions" feed (expenses and income together). */
public record TransactionItem(
        TransactionType type,
        Long id,
        String title,
        String categoryName,
        String categoryColor,
        String categoryIcon,
        BigDecimal amount,
        LocalDate date,
        LocalDateTime createdAt) {

    public enum TransactionType {
        EXPENSE,
        INCOME
    }

    public static TransactionItem of(ExpenseResponse e) {
        return new TransactionItem(TransactionType.EXPENSE, e.id(), e.title(), e.categoryName(),
                e.categoryColor(), e.categoryIcon(), e.amount(), e.expenseDate(), e.createdAt());
    }

    public static TransactionItem of(IncomeResponse i) {
        return new TransactionItem(TransactionType.INCOME, i.id(), i.source(), i.categoryName(),
                i.categoryColor(), i.categoryIcon(), i.amount(), i.incomeDate(), i.createdAt());
    }

    public boolean isExpense() {
        return type == TransactionType.EXPENSE;
    }
}
