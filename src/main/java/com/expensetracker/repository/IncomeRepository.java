package com.expensetracker.repository;

import com.expensetracker.dto.CategoryTotal;
import com.expensetracker.dto.DailyTotal;
import com.expensetracker.entity.Income;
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

public interface IncomeRepository extends JpaRepository<Income, Long>, JpaSpecificationExecutor<Income> {

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Income> findAll(Specification<Income> spec, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Optional<Income> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "category")
    List<Income> findTop5ByUserIdOrderByIncomeDateDescCreatedAtDesc(Long userId);

    long countByCategoryId(Long categoryId);

    long countByUserIdAndIncomeDateBetween(Long userId, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(i.amount), 0) from Income i where i.user.id = :userId")
    BigDecimal sumByUser(@Param("userId") Long userId);

    @Query("""
            select coalesce(sum(i.amount), 0) from Income i
            where i.user.id = :userId and i.incomeDate between :from and :to
            """)
    BigDecimal sumByUserAndDateBetween(@Param("userId") Long userId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    @Query("""
            select new com.expensetracker.dto.CategoryTotal(c.id, c.name, c.color, sum(i.amount))
            from Income i join i.category c
            where i.user.id = :userId and i.incomeDate between :from and :to
            group by c.id, c.name, c.color
            order by sum(i.amount) desc
            """)
    List<CategoryTotal> sumByCategory(@Param("userId") Long userId,
                                      @Param("from") LocalDate from,
                                      @Param("to") LocalDate to);

    @Query("""
            select new com.expensetracker.dto.DailyTotal(i.incomeDate, sum(i.amount))
            from Income i
            where i.user.id = :userId and i.incomeDate between :from and :to
            group by i.incomeDate
            order by i.incomeDate
            """)
    List<DailyTotal> sumByDay(@Param("userId") Long userId,
                              @Param("from") LocalDate from,
                              @Param("to") LocalDate to);
}
