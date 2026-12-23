package com.expensetracker.repository;

import com.expensetracker.dto.CategoryTotal;
import com.expensetracker.dto.DailyTotal;
import com.expensetracker.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data isolation rule: every method here filters by user id.
 * There is deliberately no "find by id" without a user id in the service layer.
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    /** Loads the category in the same query to avoid N+1 selects on list pages. */
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Expense> findAll(Specification<Expense> spec, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "category")
    List<Expense> findTop5ByUserIdOrderByExpenseDateDescCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = "category")
    List<Expense> findTop5ByUserIdAndExpenseDateBetweenOrderByAmountDesc(Long userId, LocalDate from, LocalDate to);

    long countByCategoryId(Long categoryId);

    long countByUserIdAndExpenseDateBetween(Long userId, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.user.id = :userId")
    BigDecimal sumByUser(@Param("userId") Long userId);

    @Query("""
            select coalesce(sum(e.amount), 0) from Expense e
            where e.user.id = :userId and e.expenseDate between :from and :to
            """)
    BigDecimal sumByUserAndDateBetween(@Param("userId") Long userId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    @Query("""
            select new com.expensetracker.dto.CategoryTotal(c.id, c.name, c.color, sum(e.amount))
            from Expense e join e.category c
            where e.user.id = :userId and e.expenseDate between :from and :to
            group by c.id, c.name, c.color
            order by sum(e.amount) desc
            """)
    List<CategoryTotal> sumByCategory(@Param("userId") Long userId,
                                      @Param("from") LocalDate from,
                                      @Param("to") LocalDate to);

    @Query("""
            select new com.expensetracker.dto.DailyTotal(e.expenseDate, sum(e.amount))
            from Expense e
            where e.user.id = :userId and e.expenseDate between :from and :to
            group by e.expenseDate
            order by e.expenseDate
            """)
    List<DailyTotal> sumByDay(@Param("userId") Long userId,
                              @Param("from") LocalDate from,
                              @Param("to") LocalDate to);
}
