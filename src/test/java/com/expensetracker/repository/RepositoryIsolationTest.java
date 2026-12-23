package com.expensetracker.repository;

import com.expensetracker.dto.CategoryTotal;
import com.expensetracker.dto.DailyTotal;
import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.PaymentMethod;
import com.expensetracker.entity.User;
import com.expensetracker.repository.spec.ExpenseSpecifications;
import com.expensetracker.repository.spec.SpecificationAggregator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the real JPQL / Criteria queries against an in-memory database and proves
 * that every query only ever sees the requesting user's rows.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(SpecificationAggregator.class)
class RepositoryIsolationTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_31 = LocalDate.of(2026, 12, 31);

    @Autowired
    private TestEntityManager em;
    @Autowired
    private ExpenseRepository expenseRepository;
    @Autowired
    private SpecificationAggregator aggregator;

    private User alice;
    private User bob;
    private Expense aliceRent;

    @BeforeEach
    void setUp() {
        alice = em.persist(new User("Alice", "alice@example.com", "hash"));
        bob = em.persist(new User("Bob", "bob@example.com", "hash"));
        Category aliceRentCat = em.persist(new Category("Rent", CategoryType.EXPENSE, "#000000", "house-door", true, alice));
        Category aliceFood = em.persist(new Category("Food", CategoryType.EXPENSE, "#111111", "basket", true, alice));
        Category bobFood = em.persist(new Category("Food", CategoryType.EXPENSE, "#111111", "basket", true, bob));

        aliceRent = em.persist(expense(alice, aliceRentCat, "Apartment rent", "18000.00", LocalDate.of(2026, 12, 3), PaymentMethod.BANK_TRANSFER));
        em.persist(expense(alice, aliceFood, "Groceries", "1200.50", LocalDate.of(2026, 12, 3), PaymentMethod.UPI));
        em.persist(expense(alice, aliceFood, "Dinner out", "799.50", LocalDate.of(2026, 12, 20), PaymentMethod.CREDIT_CARD));
        em.persist(expense(alice, aliceFood, "Old groceries", "500.00", LocalDate.of(2026, 11, 28), PaymentMethod.UPI));
        em.persist(expense(bob, bobFood, "Bob's groceries", "9999.00", LocalDate.of(2026, 12, 5), PaymentMethod.UPI));
        em.flush();
        em.clear();
    }

    private static Expense expense(User user, Category category, String title, String amount, LocalDate date, PaymentMethod method) {
        Expense e = new Expense();
        e.setUser(user);
        e.setCategory(category);
        e.setTitle(title);
        e.setAmount(new BigDecimal(amount));
        e.setExpenseDate(date);
        e.setPaymentMethod(method);
        return e;
    }

    @Test
    void findByIdAndUserIdHidesOtherUsersRecords() {
        assertThat(expenseRepository.findByIdAndUserId(aliceRent.getId(), alice.getId())).isPresent();
        assertThat(expenseRepository.findByIdAndUserId(aliceRent.getId(), bob.getId())).isEmpty();
    }

    @Test
    void sumsAreCalculatedPerUser() {
        assertThat(expenseRepository.sumByUser(alice.getId())).isEqualByComparingTo("20500.00");
        assertThat(expenseRepository.sumByUser(bob.getId())).isEqualByComparingTo("9999.00");
        assertThat(expenseRepository.sumByUserAndDateBetween(alice.getId(), DEC_1, DEC_31)).isEqualByComparingTo("20000.00");
    }

    @Test
    void sumByCategoryGroupsAndOrdersByTotal() {
        List<CategoryTotal> totals = expenseRepository.sumByCategory(alice.getId(), DEC_1, DEC_31);

        assertThat(totals).extracting(CategoryTotal::name).containsExactly("Rent", "Food");
        assertThat(totals.get(1).total()).isEqualByComparingTo("2000.00");
    }

    @Test
    void sumByDayGroupsByDate() {
        List<DailyTotal> days = expenseRepository.sumByDay(alice.getId(), DEC_1, DEC_31);

        assertThat(days).hasSize(2);
        assertThat(days.get(0).date()).isEqualTo(LocalDate.of(2026, 12, 3));
        assertThat(days.get(0).total()).isEqualByComparingTo("19200.50");
    }

    @Test
    void specificationSearchFiltersAndStaysWithinUser() {
        ExpenseFilter filter = new ExpenseFilter("groceries", null, PaymentMethod.UPI, DEC_1, DEC_31);

        Page<Expense> page = expenseRepository.findAll(ExpenseSpecifications.forUser(alice.getId(), filter), PageRequest.of(0, 10));

        // Bob's "groceries" and Alice's November groceries are both excluded
        assertThat(page.getContent()).extracting(Expense::getTitle).containsExactly("Groceries");
        assertThat(aggregator.sum(Expense.class, ExpenseSpecifications.forUser(alice.getId(), filter), "amount"))
                .isEqualByComparingTo("1200.50");
    }

    @Test
    void keywordSearchTreatsWildcardsLiterally() {
        ExpenseFilter filter = new ExpenseFilter("%", null, null, null, null);

        Page<Expense> page = expenseRepository.findAll(ExpenseSpecifications.forUser(alice.getId(), filter), PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isZero();
    }
}
