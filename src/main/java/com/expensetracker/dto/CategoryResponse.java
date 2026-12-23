package com.expensetracker.dto;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;

/**
 * @param usageCount how many expenses or income records use this category;
 *                   a category in use cannot be deleted
 */
public record CategoryResponse(
        Long id,
        String name,
        CategoryType type,
        String color,
        String icon,
        boolean defaultCategory,
        long usageCount) {

    public static CategoryResponse from(Category category, long usageCount) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(),
                category.getColor(), category.getIcon(), category.isDefaultCategory(), usageCount);
    }
}
