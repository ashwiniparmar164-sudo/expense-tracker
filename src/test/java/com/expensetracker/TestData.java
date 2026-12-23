package com.expensetracker;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.Income;
import com.expensetracker.entity.PaymentMethod;
import com.expensetracker.entity.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Builders for test entities, so each test only spells out what it cares about. */
public final class TestData {

    private TestData() {
    }

    public static User user(Long id, String email) {
        User user = new User("Test User", email, "hash");
        user.setId(id);
        return user;
    }

    public static Category category(Long id, String name, CategoryType type, User owner) {
        Category category = new Category(name, type, "#123456", "tag", false, owner);
        category.setId(id);
        return category;
    }

    public static Expense expense(Long id, String title, String amount, Category category, User owner, LocalDate date) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setTitle(title);
        expense.setAmount(new BigDecimal(amount));
        expense.setCategory(category);
        expense.setUser(owner);
        expense.setExpenseDate(date);
        expense.setPaymentMethod(PaymentMethod.UPI);
        expense.setCreatedAt(date.atStartOfDay());
        return expense;
    }

    public static Income income(Long id, String source, String amount, Category category, User owner, LocalDate date) {
        Income income = new Income();
        income.setId(id);
        income.setSource(source);
        income.setAmount(new BigDecimal(amount));
        income.setCategory(category);
        income.setUser(owner);
        income.setIncomeDate(date);
        income.setCreatedAt(LocalDateTime.of(date, java.time.LocalTime.NOON));
        return income;
    }
}
