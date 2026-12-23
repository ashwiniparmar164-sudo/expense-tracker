package com.expensetracker.service;

import com.expensetracker.dto.CategoryRequest;
import com.expensetracker.dto.CategoryResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.User;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.DuplicateResourceException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final UserRepository userRepository;

    public CategoryService(CategoryRepository categoryRepository, ExpenseRepository expenseRepository,
                           IncomeRepository incomeRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.userRepository = userRepository;
    }

    /** Copies the default categories into a newly registered account. */
    @Transactional
    public void createDefaultCategories(User user) {
        List<Category> categories = DefaultCategories.ALL.stream()
                .map(d -> new Category(d.name(), d.type(), d.color(), d.icon(), true, user))
                .toList();
        categoryRepository.saveAll(categories);
    }

    public List<CategoryResponse> findAll(Long userId, CategoryType type) {
        List<Category> categories = type == null
                ? categoryRepository.findByUserIdOrderByTypeAscNameAsc(userId)
                : categoryRepository.findByUserIdAndTypeOrderByNameAsc(userId, type);
        return categories.stream()
                .map(c -> CategoryResponse.from(c, usageCount(c)))
                .toList();
    }

    public CategoryResponse findById(Long userId, Long categoryId) {
        Category category = getOwnedCategory(userId, categoryId);
        return CategoryResponse.from(category, usageCount(category));
    }

    /**
     * Loads a category for use in an expense or income record. Throws if the category
     * belongs to another user or is the wrong type (e.g. an income category on an expense).
     */
    public Category getOwnedCategory(Long userId, Long categoryId, CategoryType expectedType) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new BusinessRuleException("categoryId", "Please choose a valid category"));
        if (category.getType() != expectedType) {
            throw new BusinessRuleException("categoryId",
                    "Please choose " + (expectedType == CategoryType.EXPENSE ? "an expense" : "an income") + " category");
        }
        return category;
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(userId, request.getType(), name)) {
            throw new DuplicateResourceException("name", "You already have a category called '" + name + "'");
        }
        User owner = userRepository.getReferenceById(userId);
        Category category = new Category(name, request.getType(), request.getColor().toLowerCase(),
                request.getIcon(), false, owner);
        return CategoryResponse.from(categoryRepository.save(category), 0);
    }

    /** Renames or recolours a category. The type is fixed once records may depend on it. */
    @Transactional
    public CategoryResponse update(Long userId, Long categoryId, CategoryRequest request) {
        Category category = getOwnedCategory(userId, categoryId);
        String name = request.getName().trim();
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(userId, category.getType(), name, categoryId)) {
            throw new DuplicateResourceException("name", "You already have a category called '" + name + "'");
        }
        category.setName(name);
        category.setColor(request.getColor().toLowerCase());
        category.setIcon(request.getIcon());
        return CategoryResponse.from(category, usageCount(category));
    }

    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = getOwnedCategory(userId, categoryId);
        long used = usageCount(category);
        if (used > 0) {
            throw new BusinessRuleException("'" + category.getName() + "' is used by " + used
                    + (used == 1 ? " record" : " records") + ". Move or delete those records first.");
        }
        categoryRepository.delete(category);
    }

    private Category getOwnedCategory(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
    }

    private long usageCount(Category category) {
        return category.getType() == CategoryType.EXPENSE
                ? expenseRepository.countByCategoryId(category.getId())
                : incomeRepository.countByCategoryId(category.getId());
    }
}
