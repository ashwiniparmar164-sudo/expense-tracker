package com.expensetracker.service;

import com.expensetracker.dto.IncomeFilter;
import com.expensetracker.dto.IncomeRequest;
import com.expensetracker.dto.IncomeResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Income;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.spec.IncomeSpecifications;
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

@Service
@Transactional(readOnly = true)
public class IncomeService {

    static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "date", "incomeDate",
            "incomeDate", "incomeDate",
            "amount", "amount",
            "source", "source",
            "category", "category.name",
            "createdAt", "createdAt");

    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "incomeDate");

    private final IncomeRepository incomeRepository;
    private final CategoryService categoryService;
    private final UserRepository userRepository;
    private final SpecificationAggregator aggregator;

    public IncomeService(IncomeRepository incomeRepository, CategoryService categoryService,
                         UserRepository userRepository, SpecificationAggregator aggregator) {
        this.incomeRepository = incomeRepository;
        this.categoryService = categoryService;
        this.userRepository = userRepository;
        this.aggregator = aggregator;
    }

    public BigDecimal totalAmount(Long userId, IncomeFilter filter) {
        validateDateRange(filter);
        return aggregator.sum(Income.class, IncomeSpecifications.forUser(userId, filter), "amount");
    }

    private static void validateDateRange(IncomeFilter filter) {
        if (filter != null && filter.getFrom() != null && filter.getTo() != null
                && filter.getFrom().isAfter(filter.getTo())) {
            throw new BusinessRuleException("from", "The start date must be on or before the end date");
        }
    }

    public Page<IncomeResponse> search(Long userId, IncomeFilter filter, Pageable pageable) {
        validateDateRange(filter);
        Pageable safePageable = PageRequests.sanitize(pageable, SORTABLE_FIELDS, DEFAULT_SORT);
        return incomeRepository.findAll(IncomeSpecifications.forUser(userId, filter), safePageable)
                .map(IncomeResponse::from);
    }

    public IncomeResponse findById(Long userId, Long incomeId) {
        return IncomeResponse.from(getOwnedIncome(userId, incomeId));
    }

    @Transactional
    public IncomeResponse create(Long userId, IncomeRequest request) {
        Category category = categoryService.getOwnedCategory(userId, request.getCategoryId(), CategoryType.INCOME);
        Income income = new Income();
        income.setUser(userRepository.getReferenceById(userId));
        apply(income, request, category);
        return IncomeResponse.from(incomeRepository.save(income));
    }

    @Transactional
    public IncomeResponse update(Long userId, Long incomeId, IncomeRequest request) {
        Income income = getOwnedIncome(userId, incomeId);
        Category category = categoryService.getOwnedCategory(userId, request.getCategoryId(), CategoryType.INCOME);
        apply(income, request, category);
        return IncomeResponse.from(incomeRepository.saveAndFlush(income));
    }

    @Transactional
    public void delete(Long userId, Long incomeId) {
        incomeRepository.delete(getOwnedIncome(userId, incomeId));
    }

    private Income getOwnedIncome(Long userId, Long incomeId) {
        return incomeRepository.findByIdAndUserId(incomeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Income", incomeId));
    }

    private static void apply(Income income, IncomeRequest request, Category category) {
        income.setSource(request.getSource().trim());
        income.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        income.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        income.setIncomeDate(request.getIncomeDate());
        income.setCategory(category);
    }
}
