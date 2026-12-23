package com.expensetracker.repository.spec;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Runs SELECT SUM(attribute) for any Specification. Lets the list pages show
 * "total of the filtered results" with the same WHERE clause as the table, in one query.
 */
@Component
public class SpecificationAggregator {

    private final EntityManager entityManager;

    public SpecificationAggregator(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public <T> BigDecimal sum(Class<T> entityType, Specification<T> spec, String attribute) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<BigDecimal> query = cb.createQuery(BigDecimal.class);
        Root<T> root = query.from(entityType);
        query.select(cb.coalesce(cb.sum(root.get(attribute)), BigDecimal.ZERO));
        jakarta.persistence.criteria.Predicate predicate = spec.toPredicate(root, query, cb);
        if (predicate != null) {
            query.where(predicate);
        }
        return entityManager.createQuery(query).getSingleResult();
    }
}
