package com.expensetracker.dto;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.Income;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record IncomeResponse(
        Long id,
        String source,
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        String categoryColor,
        String categoryIcon,
        String description,
        LocalDate incomeDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static IncomeResponse from(Income income) {
        Category category = income.getCategory();
        return new IncomeResponse(
                income.getId(),
                income.getSource(),
                income.getAmount(),
                category.getId(),
                category.getName(),
                category.getColor(),
                category.getIcon(),
                income.getDescription(),
                income.getIncomeDate(),
                income.getCreatedAt(),
                income.getUpdatedAt());
    }

    public IncomeRequest toRequest() {
        return new IncomeRequest(source, amount, categoryId, description, incomeDate);
    }
}
