package com.expensetracker.controller.web;

import com.expensetracker.dto.CategoryRequest;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.exception.DuplicateResourceException;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Category create/edit happens in a modal on the list page; errors come back as notifications. */
@Controller
@RequestMapping("/categories")
public class CategoryController {

    /** Icons offered in the picker. Free text is also validated server side. */
    static final List<String> ICONS = List.of(
            "tag", "basket", "cup-hot", "car-front", "bus-front", "fuel-pump", "bag", "cart", "film", "controller",
            "music-note-beamed", "mortarboard", "book", "heart-pulse", "capsule", "house-door", "lightning-charge",
            "receipt", "wifi", "phone", "airplane", "gift", "piggy-bank", "briefcase", "laptop", "shop",
            "graph-up-arrow", "cash-stack", "bank", "three-dots");

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserPrincipal user, Model model) {
        model.addAttribute("expenseCategories", categoryService.findAll(user.getId(), CategoryType.EXPENSE));
        model.addAttribute("incomeCategories", categoryService.findAll(user.getId(), CategoryType.INCOME));
        model.addAttribute("icons", ICONS);
        return "categories/list";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal UserPrincipal user,
                         @Valid @ModelAttribute CategoryRequest request,
                         BindingResult bindingResult,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            redirect.addFlashAttribute("error", firstError(bindingResult));
            return "redirect:/categories";
        }
        try {
            categoryService.create(user.getId(), request);
            redirect.addFlashAttribute("success", "Category \"" + request.getName().trim() + "\" created");
        } catch (DuplicateResourceException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/categories";
    }

    @PostMapping("/{id}")
    public String update(@AuthenticationPrincipal UserPrincipal user,
                         @PathVariable Long id,
                         @Valid @ModelAttribute CategoryRequest request,
                         BindingResult bindingResult,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            redirect.addFlashAttribute("error", firstError(bindingResult));
            return "redirect:/categories";
        }
        try {
            categoryService.update(user.getId(), id, request);
            redirect.addFlashAttribute("success", "Category updated");
        } catch (DuplicateResourceException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id, RedirectAttributes redirect) {
        try {
            categoryService.delete(user.getId(), id);
            redirect.addFlashAttribute("success", "Category deleted");
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/categories";
    }

    private static String firstError(BindingResult result) {
        return result.getAllErrors().isEmpty() ? "Invalid input" : result.getAllErrors().get(0).getDefaultMessage();
    }
}
