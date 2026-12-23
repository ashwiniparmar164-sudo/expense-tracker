package com.expensetracker.service;

import com.expensetracker.TestData;
import com.expensetracker.dto.IncomeRequest;
import com.expensetracker.dto.IncomeResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.spec.SpecificationAggregator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomeServiceTest {

    private static final Long ALICE = 1L;
    private static final Long BOB = 2L;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);

    @Mock
    private IncomeRepository incomeRepository;
    @Mock
    private CategoryService categoryService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SpecificationAggregator aggregator;

    @InjectMocks
    private IncomeService incomeService;

    private User alice;
    private Category salary;

    @BeforeEach
    void setUp() {
        alice = TestData.user(ALICE, "alice@example.com");
        salary = TestData.category(20L, "Salary", CategoryType.INCOME, alice);
    }

    @Test
    void createUsesAnIncomeCategoryOwnedByTheUser() {
        when(categoryService.getOwnedCategory(ALICE, 20L, CategoryType.INCOME)).thenReturn(salary);
        when(userRepository.getReferenceById(ALICE)).thenReturn(alice);
        when(incomeRepository.save(any(Income.class))).thenAnswer(inv -> inv.getArgument(0));

        IncomeResponse response = incomeService.create(ALICE,
                new IncomeRequest(" December salary ", new BigDecimal("85000"), 20L, "Net pay", DATE));

        ArgumentCaptor<Income> captor = ArgumentCaptor.forClass(Income.class);
        verify(incomeRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(alice);
        assertThat(captor.getValue().getAmount()).isEqualTo(new BigDecimal("85000.00"));
        assertThat(response.source()).isEqualTo("December salary");
        assertThat(response.categoryName()).isEqualTo("Salary");
    }

    @Test
    void updateChangesOwnedIncome() {
        Income existing = TestData.income(7L, "Freelance", "1000.00", salary, alice, DATE);
        when(incomeRepository.findByIdAndUserId(7L, ALICE)).thenReturn(Optional.of(existing));
        when(categoryService.getOwnedCategory(ALICE, 20L, CategoryType.INCOME)).thenReturn(salary);
        when(incomeRepository.saveAndFlush(existing)).thenReturn(existing);

        incomeService.update(ALICE, 7L, new IncomeRequest("Freelance - final", new BigDecimal("1500"), 20L, null, DATE));

        assertThat(existing.getSource()).isEqualTo("Freelance - final");
        assertThat(existing.getAmount()).isEqualByComparingTo("1500");
    }

    @Test
    void cannotReadUpdateOrDeleteAnotherUsersIncome() {
        when(incomeRepository.findByIdAndUserId(7L, BOB)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> incomeService.findById(BOB, 7L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> incomeService.update(BOB, 7L,
                new IncomeRequest("x", BigDecimal.ONE, 20L, null, DATE))).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> incomeService.delete(BOB, 7L)).isInstanceOf(ResourceNotFoundException.class);

        verify(incomeRepository, never()).delete(any(Income.class));
        verify(incomeRepository, never()).saveAndFlush(any());
    }

    @Test
    void deleteRemovesOwnedIncome() {
        Income existing = TestData.income(7L, "Bonus", "5000.00", salary, alice, DATE);
        when(incomeRepository.findByIdAndUserId(7L, ALICE)).thenReturn(Optional.of(existing));

        incomeService.delete(ALICE, 7L);

        verify(incomeRepository).delete(existing);
    }
}
