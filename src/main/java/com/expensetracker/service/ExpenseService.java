package com.expensetracker.service;

import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Expense;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.spec.ExpenseSpecifications;
import com.expensetracker.repository.spec.SpecificationAggregator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Business logic for expenses. Every public method takes the id of the logged-in user
 * and only ever reads or writes that user's rows.
 */
@Service
@Transactional(readOnly = true)
public class ExpenseService {

    /** Public sort key -> entity property. */
    static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "date", "expenseDate",
            "expenseDate", "expenseDate",
            "amount", "amount",
            "title", "title",
            "category", "category.name",
            "paymentMethod", "paymentMethod",
            "createdAt", "createdAt");

    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "expenseDate");

    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;
    private final UserRepository userRepository;
    private final SpecificationAggregator aggregator;

    public ExpenseService(ExpenseRepository expenseRepository, CategoryService categoryService,
                          UserRepository userRepository, SpecificationAggregator aggregator) {
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
        this.userRepository = userRepository;
        this.aggregator = aggregator;
    }

    public Page<ExpenseResponse> search(Long userId, ExpenseFilter filter, Pageable pageable) {
        validateDateRange(filter);
        Pageable safePageable = PageRequests.sanitize(pageable, SORTABLE_FIELDS, DEFAULT_SORT);
        return expenseRepository.findAll(ExpenseSpecifications.forUser(userId, filter), safePageable)
                .map(ExpenseResponse::from);
    }

    public ExpenseResponse findById(Long userId, Long expenseId) {
        return ExpenseResponse.from(getOwnedExpense(userId, expenseId));
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request) {
        Category category = categoryService.getOwnedCategory(userId, request.getCategoryId(), CategoryType.EXPENSE);
        Expense expense = new Expense();
        expense.setUser(userRepository.getReferenceById(userId));
        apply(expense, request, category);
        return ExpenseResponse.from(expenseRepository.save(expense));
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long expenseId, ExpenseRequest request) {
        Expense expense = getOwnedExpense(userId, expenseId);
        Category category = categoryService.getOwnedCategory(userId, request.getCategoryId(), CategoryType.EXPENSE);
        apply(expense, request, category);
        // Flush now so the response carries the updated timestamp set by @PreUpdate
        return ExpenseResponse.from(expenseRepository.saveAndFlush(expense));
    }

    @Transactional
    public void delete(Long userId, Long expenseId) {
        Expense expense = getOwnedExpense(userId, expenseId);
        expenseRepository.delete(expense);
    }

    /** Ownership check: a missing record and another user's record look identical to the caller. */
    private Expense getOwnedExpense(Long userId, Long expenseId) {
        return expenseRepository.findByIdAndUserId(expenseId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", expenseId));
    }

    private static void apply(Expense expense, ExpenseRequest request, Category category) {
        expense.setTitle(request.getTitle().trim());
        expense.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        expense.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        expense.setExpenseDate(request.getExpenseDate());
        expense.setPaymentMethod(request.getPaymentMethod());
        expense.setCategory(category);
    }

    static void validateDateRange(ExpenseFilter filter) {
        if (filter != null && filter.getFrom() != null && filter.getTo() != null
                && filter.getFrom().isAfter(filter.getTo())) {
            throw new BusinessRuleException("from", "The start date must be on or before the end date");
        }
    }

    /** Total amount of all expenses matching the filter (not just the current page). */
    public BigDecimal totalAmount(Long userId, ExpenseFilter filter) {
        validateDateRange(filter);
        return aggregator.sum(Expense.class, ExpenseSpecifications.forUser(userId, filter), "amount");
    }
}
