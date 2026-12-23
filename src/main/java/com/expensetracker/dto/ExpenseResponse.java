package com.expensetracker.dto;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Read model for an expense. Entities never leave the service layer. */
public record ExpenseResponse(
        Long id,
        String title,
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        String categoryColor,
        String categoryIcon,
        String description,
        LocalDate expenseDate,
        PaymentMethod paymentMethod,
        String paymentMethodLabel,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ExpenseResponse from(Expense expense) {
        Category category = expense.getCategory();
        return new ExpenseResponse(
                expense.getId(),
                expense.getTitle(),
                expense.getAmount(),
                category.getId(),
                category.getName(),
                category.getColor(),
                category.getIcon(),
                expense.getDescription(),
                expense.getExpenseDate(),
                expense.getPaymentMethod(),
                expense.getPaymentMethod().getLabel(),
                expense.getCreatedAt(),
                expense.getUpdatedAt());
    }

    /** Converts back to a form object for the edit page. */
    public ExpenseRequest toRequest() {
        return new ExpenseRequest(title, amount, categoryId, description, expenseDate, paymentMethod);
    }
}
