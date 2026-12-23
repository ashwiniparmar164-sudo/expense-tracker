package com.expensetracker.repository.spec;

import com.expensetracker.dto.IncomeFilter;
import com.expensetracker.entity.Income;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class IncomeSpecifications {

    private IncomeSpecifications() {
    }

    public static Specification<Income> forUser(Long userId, IncomeFilter filter) {
        Specification<Income> spec = (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
        if (filter == null) {
            return spec;
        }
        if (StringUtils.hasText(filter.getKeyword())) {
            String pattern = "%" + SpecificationUtils.escapeLike(filter.getKeyword().trim().toLowerCase()) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("source")), pattern, SpecificationUtils.LIKE_ESCAPE),
                    cb.like(cb.lower(root.get("description")), pattern, SpecificationUtils.LIKE_ESCAPE)));
        }
        if (filter.getCategoryId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), filter.getCategoryId()));
        }
        if (filter.getFrom() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("incomeDate"), filter.getFrom()));
        }
        if (filter.getTo() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("incomeDate"), filter.getTo()));
        }
        return spec;
    }
}
