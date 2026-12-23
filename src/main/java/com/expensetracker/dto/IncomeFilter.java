package com.expensetracker.dto;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

public class IncomeFilter {

    private String keyword;
    private Long categoryId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    public IncomeFilter() {
    }

    public IncomeFilter(String keyword, Long categoryId, LocalDate from, LocalDate to) {
        this.keyword = keyword;
        this.categoryId = categoryId;
        this.from = from;
        this.to = to;
    }

    public boolean isActive() {
        return StringUtils.hasText(keyword) || categoryId != null || from != null || to != null;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }
}
