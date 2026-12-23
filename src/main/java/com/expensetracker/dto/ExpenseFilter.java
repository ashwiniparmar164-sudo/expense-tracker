package com.expensetracker.dto;

import com.expensetracker.entity.PaymentMethod;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

/** Optional search criteria for the expense list. Every field may be null. */
public class ExpenseFilter {

    private String keyword;
    private Long categoryId;
    private PaymentMethod paymentMethod;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    public ExpenseFilter() {
    }

    public ExpenseFilter(String keyword, Long categoryId, PaymentMethod paymentMethod, LocalDate from, LocalDate to) {
        this.keyword = keyword;
        this.categoryId = categoryId;
        this.paymentMethod = paymentMethod;
        this.from = from;
        this.to = to;
    }

    public boolean isActive() {
        return StringUtils.hasText(keyword) || categoryId != null || paymentMethod != null || from != null || to != null;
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

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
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
