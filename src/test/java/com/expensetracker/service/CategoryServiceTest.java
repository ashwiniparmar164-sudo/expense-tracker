package com.expensetracker.service;

import com.expensetracker.TestData;
import com.expensetracker.dto.CategoryRequest;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.User;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.DuplicateResourceException;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    private static final Long ALICE = 1L;

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private IncomeRepository incomeRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CategoryService categoryService;

    private User alice;

    @BeforeEach
    void setUp() {
        alice = TestData.user(ALICE, "alice@example.com");
    }

    @Test
    @SuppressWarnings("unchecked")
    void createsNineExpenseAndFiveIncomeDefaults() {
        categoryService.createDefaultCategories(alice);

        ArgumentCaptor<List<Category>> captor = ArgumentCaptor.forClass(List.class);
        verify(categoryRepository).saveAll(captor.capture());
        List<Category> saved = captor.getValue();
        assertThat(saved).hasSize(14).allSatisfy(c -> {
            assertThat(c.getUser()).isSameAs(alice);
            assertThat(c.isDefaultCategory()).isTrue();
        });
        assertThat(saved).filteredOn(c -> c.getType() == CategoryType.EXPENSE).extracting(Category::getName)
                .containsExactly("Food", "Transportation", "Shopping", "Entertainment", "Education",
                        "Healthcare", "Rent", "Bills", "Other");
        assertThat(saved).filteredOn(c -> c.getType() == CategoryType.INCOME).extracting(Category::getName)
                .containsExactly("Salary", "Freelancing", "Business", "Investments", "Other");
    }

    @Test
    void getOwnedCategoryRejectsWrongType() {
        Category salary = TestData.category(20L, "Salary", CategoryType.INCOME, alice);
        when(categoryRepository.findByIdAndUserId(20L, ALICE)).thenReturn(Optional.of(salary));

        assertThatThrownBy(() -> categoryService.getOwnedCategory(ALICE, 20L, CategoryType.EXPENSE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("expense category");
    }

    @Test
    void getOwnedCategoryRejectsAnotherUsersCategory() {
        when(categoryRepository.findByIdAndUserId(99L, ALICE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getOwnedCategory(ALICE, 99L, CategoryType.EXPENSE))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRejectsDuplicateNameIgnoringCase() {
        when(categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(ALICE, CategoryType.EXPENSE, "food")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(ALICE, new CategoryRequest(" food ", CategoryType.EXPENSE, "#ffffff", "tag")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void deleteIsBlockedWhileCategoryIsInUse() {
        Category food = TestData.category(10L, "Food", CategoryType.EXPENSE, alice);
        when(categoryRepository.findByIdAndUserId(10L, ALICE)).thenReturn(Optional.of(food));
        when(expenseRepository.countByCategoryId(10L)).thenReturn(3L);

        assertThatThrownBy(() -> categoryService.delete(ALICE, 10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("used by 3 records");
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesUnusedCategory() {
        Category pets = TestData.category(11L, "Pets", CategoryType.EXPENSE, alice);
        when(categoryRepository.findByIdAndUserId(11L, ALICE)).thenReturn(Optional.of(pets));
        when(expenseRepository.countByCategoryId(11L)).thenReturn(0L);

        categoryService.delete(ALICE, 11L);

        verify(categoryRepository).delete(pets);
    }
}
