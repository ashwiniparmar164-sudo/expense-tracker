package com.expensetracker.dto;

import com.expensetracker.entity.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CategoryRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 50, message = "Name must be at most 50 characters")
    @Pattern(regexp = "^[\\p{L}\\p{N} &'()\\-/.]+$", message = "Name contains unsupported characters")
    private String name;

    @NotNull(message = "Type is required")
    private CategoryType type;

    @NotBlank(message = "Colour is required")
    @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Colour must be a hex value such as #4f46e5")
    private String color = "#6366f1";

    // Restricted to icon-name characters because the value is rendered into a CSS class
    @NotBlank(message = "Icon is required")
    @Pattern(regexp = "^[a-z0-9-]{1,50}$", message = "Invalid icon name")
    private String icon = "tag";

    public CategoryRequest() {
    }

    public CategoryRequest(String name, CategoryType type, String color, String icon) {
        this.name = name;
        this.type = type;
        this.color = color;
        this.icon = icon;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CategoryType getType() {
        return type;
    }

    public void setType(CategoryType type) {
        this.type = type;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
