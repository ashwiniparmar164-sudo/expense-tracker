package com.expensetracker.repository.spec;

import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.entity.Expense;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Builds a dynamic WHERE clause from the optional filter fields.
 * The user restriction is always applied first and cannot be skipped.
 */
public final class ExpenseSpecifications {

    private ExpenseSpecifications() {
    }

    public static Specification<Expense> forUser(Long userId, ExpenseFilter filter) {
        Specification<Expense> spec = belongsTo(userId);
        if (filter == null) {
            return spec;
        }
        if (StringUtils.hasText(filter.getKeyword())) {
            spec = spec.and(matchesKeyword(filter.getKeyword()));
        }
        if (filter.getCategoryId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), filter.getCategoryId()));
        }
        if (filter.getPaymentMethod() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("paymentMethod"), filter.getPaymentMethod()));
        }
        if (filter.getFrom() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("expenseDate"), filter.getFrom()));
        }
        if (filter.getTo() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("expenseDate"), filter.getTo()));
        }
        return spec;
    }

    static Specification<Expense> belongsTo(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
    }

    /** Case-insensitive search in title and description. The value is bound as a parameter, so it is injection-safe. */
    static Specification<Expense> matchesKeyword(String keyword) {
        String pattern = "%" + SpecificationUtils.escapeLike(keyword.trim().toLowerCase()) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, SpecificationUtils.LIKE_ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, SpecificationUtils.LIKE_ESCAPE));
    }
}
