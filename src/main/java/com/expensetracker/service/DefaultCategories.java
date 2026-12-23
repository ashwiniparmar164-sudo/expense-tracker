package com.expensetracker.service;

import com.expensetracker.entity.CategoryType;

import java.util.List;

/** The starter categories every new account receives. */
public final class DefaultCategories {

    public record Definition(String name, CategoryType type, String color, String icon) {
    }

    public static final List<Definition> ALL = List.of(
            new Definition("Food", CategoryType.EXPENSE, "#f97316", "basket"),
            new Definition("Transportation", CategoryType.EXPENSE, "#0ea5e9", "car-front"),
            new Definition("Shopping", CategoryType.EXPENSE, "#ec4899", "bag"),
            new Definition("Entertainment", CategoryType.EXPENSE, "#a855f7", "film"),
            new Definition("Education", CategoryType.EXPENSE, "#6366f1", "mortarboard"),
            new Definition("Healthcare", CategoryType.EXPENSE, "#ef4444", "heart-pulse"),
            new Definition("Rent", CategoryType.EXPENSE, "#14b8a6", "house-door"),
            new Definition("Bills", CategoryType.EXPENSE, "#eab308", "receipt"),
            new Definition("Other", CategoryType.EXPENSE, "#64748b", "three-dots"),

            new Definition("Salary", CategoryType.INCOME, "#10b981", "briefcase"),
            new Definition("Freelancing", CategoryType.INCOME, "#3b82f6", "laptop"),
            new Definition("Business", CategoryType.INCOME, "#8b5cf6", "shop"),
            new Definition("Investments", CategoryType.INCOME, "#f59e0b", "graph-up-arrow"),
            new Definition("Other", CategoryType.INCOME, "#64748b", "three-dots")
    );

    private DefaultCategories() {
    }
}
