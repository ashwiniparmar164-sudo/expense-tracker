package com.expensetracker.service;

import com.expensetracker.TestData;
import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.PaymentMethod;
import com.expensetracker.entity.User;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.spec.SpecificationAggregator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    private static final Long ALICE = 1L;
    private static final Long BOB = 2L;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 10);

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private CategoryService categoryService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SpecificationAggregator aggregator;

    @InjectMocks
    private ExpenseService expenseService;

    private User alice;
    private Category food;

    @BeforeEach
    void setUp() {
        alice = TestData.user(ALICE, "alice@example.com");
        food = TestData.category(10L, "Food", CategoryType.EXPENSE, alice);
    }

    private static ExpenseRequest request(String title, String amount) {
        return new ExpenseRequest(title, new BigDecimal(amount), 10L, "  ", DATE, PaymentMethod.CASH);
    }

    @Nested
    class Create {

        @Test
        void savesExpenseForTheCurrentUserWithCleanedValues() {
            when(categoryService.getOwnedCategory(ALICE, 10L, CategoryType.EXPENSE)).thenReturn(food);
            when(userRepository.getReferenceById(ALICE)).thenReturn(alice);
            when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> {
                Expense e = inv.getArgument(0);
                e.setId(100L);
                return e;
            });

            ExpenseResponse response = expenseService.create(ALICE, request("  Groceries  ", "249.5"));

            ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
            verify(expenseRepository).save(captor.capture());
            Expense saved = captor.getValue();
            assertThat(saved.getUser()).isSameAs(alice);
            assertThat(saved.getCategory()).isSameAs(food);
            assertThat(saved.getTitle()).isEqualTo("Groceries");
            assertThat(saved.getAmount()).isEqualTo(new BigDecimal("249.50"));   // scale 2
            assertThat(saved.getDescription()).isNull();                          // blank -> null
            assertThat(response.id()).isEqualTo(100L);
            assertThat(response.categoryName()).isEqualTo("Food");
        }

        @Test
        void rejectsCategoryThatIsNotAnOwnedExpenseCategory() {
            when(categoryService.getOwnedCategory(ALICE, 10L, CategoryType.EXPENSE))
                    .thenThrow(new BusinessRuleException("categoryId", "Please choose a valid category"));

            assertThatThrownBy(() -> expenseService.create(ALICE, request("Taxi", "100")))
                    .isInstanceOf(BusinessRuleException.class);
            verify(expenseRepository, never()).save(any());
        }
    }

    @Nested
    class Update {

        @Test
        void updatesOwnedExpense() {
            Expense existing = TestData.expense(5L, "Old title", "10.00", food, alice, DATE.minusDays(3));
            when(expenseRepository.findByIdAndUserId(5L, ALICE)).thenReturn(Optional.of(existing));
            when(categoryService.getOwnedCategory(ALICE, 10L, CategoryType.EXPENSE)).thenReturn(food);
            when(expenseRepository.saveAndFlush(existing)).thenReturn(existing);

            ExpenseResponse response = expenseService.update(ALICE, 5L, request("New title", "99.99"));

            assertThat(response.title()).isEqualTo("New title");
            assertThat(existing.getAmount()).isEqualByComparingTo("99.99");
            assertThat(existing.getExpenseDate()).isEqualTo(DATE);
            assertThat(existing.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
        }

        @Test
        void cannotUpdateAnotherUsersExpense() {
            // Bob asks for expense 5, which belongs to Alice: the user-scoped query finds nothing
            when(expenseRepository.findByIdAndUserId(5L, BOB)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> expenseService.update(BOB, 5L, request("Hacked", "1")))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(expenseRepository, never()).saveAndFlush(any());
            verifyNoInteractions(categoryService);
        }
    }

    @Nested
    class Delete {

        @Test
        void deletesOwnedExpense() {
            Expense existing = TestData.expense(5L, "Coffee", "120.00", food, alice, DATE);
            when(expenseRepository.findByIdAndUserId(5L, ALICE)).thenReturn(Optional.of(existing));

            expenseService.delete(ALICE, 5L);

            verify(expenseRepository).delete(existing);
        }

        @Test
        void cannotDeleteAnotherUsersExpense() {
            when(expenseRepository.findByIdAndUserId(5L, BOB)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> expenseService.delete(BOB, 5L))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(expenseRepository, never()).delete(any(Expense.class));
        }
    }

    @Nested
    class Search {

        @Test
        @SuppressWarnings("unchecked")
        void mapsResultsAndUsesSanitisedSort() {
            Expense e = TestData.expense(1L, "Rent", "18000.00", food, alice, DATE);
            when(expenseRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(e)));

            var page = expenseService.search(ALICE, new ExpenseFilter(), PageRequest.of(0, 10, Sort.by("amount")));

            assertThat(page.getContent()).extracting(ExpenseResponse::title).containsExactly("Rent");
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            verify(expenseRepository).findAll(any(Specification.class), pageable.capture());
            assertThat(pageable.getValue().getSort().getOrderFor("amount")).isNotNull();
        }

        @Test
        void rejectsInvertedDateRange() {
            ExpenseFilter filter = new ExpenseFilter(null, null, null, DATE, DATE.minusDays(1));

            assertThatThrownBy(() -> expenseService.search(ALICE, filter, PageRequest.of(0, 10)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("start date");
            verifyNoInteractions(expenseRepository);
        }

        @Test
        @SuppressWarnings("unchecked")
        void totalAmountDelegatesToAggregator() {
            when(aggregator.sum(eq(Expense.class), any(Specification.class), eq("amount"))).thenReturn(new BigDecimal("1500.00"));

            assertThat(expenseService.totalAmount(ALICE, new ExpenseFilter())).isEqualByComparingTo("1500.00");
        }
    }
}
