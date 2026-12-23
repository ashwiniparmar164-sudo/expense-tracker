package com.expensetracker.controller.web;

import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.PaymentMethod;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.CategoryService;
import com.expensetracker.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Thin controller: it binds and validates input, calls the service, and picks a view.
 * The user id always comes from the authenticated principal.
 */
@Controller
@RequestMapping("/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final CategoryService categoryService;
    private final Clock clock;

    public ExpenseController(ExpenseService expenseService, CategoryService categoryService, Clock clock) {
        this.expenseService = expenseService;
        this.categoryService = categoryService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserPrincipal user,
                       @ModelAttribute("filter") ExpenseFilter filter,
                       BindingResult ignoredInvalidFilterValues, // malformed values are dropped, not fatal
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "date") String sort,
                       @RequestParam(defaultValue = "desc") String dir,
                       Model model) {
        ListParams params = new ListParams("/expenses", page, size, sort, dir)
                .filter("keyword", filter.getKeyword())
                .filter("categoryId", filter.getCategoryId())
                .filter("paymentMethod", filter.getPaymentMethod())
                .filter("from", filter.getFrom())
                .filter("to", filter.getTo());

        Page<ExpenseResponse> expenses;
        BigDecimal total;
        try {
            expenses = expenseService.search(user.getId(), filter, params.toPageable());
            total = expenseService.totalAmount(user.getId(), filter);
        } catch (BusinessRuleException ex) {
            model.addAttribute("filterError", ex.getMessage());
            expenses = Page.empty(params.toPageable());
            total = BigDecimal.ZERO;
        }

        model.addAttribute("expenses", expenses);
        model.addAttribute("filteredTotal", total);
        model.addAttribute("params", params);
        model.addAttribute("categories", categoryService.findAll(user.getId(), CategoryType.EXPENSE));
        return "expenses/list";
    }

    @GetMapping("/new")
    public String createForm(@AuthenticationPrincipal UserPrincipal user, Model model) {
        ExpenseRequest form = new ExpenseRequest();
        form.setExpenseDate(LocalDate.now(clock));
        form.setPaymentMethod(PaymentMethod.UPI);
        return showForm(user, form, null, model);
    }

    @PostMapping
    public String create(@AuthenticationPrincipal UserPrincipal user,
                         @Valid @ModelAttribute("expense") ExpenseRequest form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(user, form, null, model);
        }
        try {
            expenseService.create(user.getId(), form);
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return showForm(user, form, null, model);
        }
        redirect.addFlashAttribute("success", "Expense \"" + form.getTitle().trim() + "\" added");
        return "redirect:/expenses";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id, Model model) {
        ExpenseRequest form = expenseService.findById(user.getId(), id).toRequest();
        return showForm(user, form, id, model);
    }

    @PostMapping("/{id}")
    public String update(@AuthenticationPrincipal UserPrincipal user,
                         @PathVariable Long id,
                         @Valid @ModelAttribute("expense") ExpenseRequest form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(user, form, id, model);
        }
        try {
            expenseService.update(user.getId(), id, form);
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return showForm(user, form, id, model);
        }
        redirect.addFlashAttribute("success", "Expense updated");
        return "redirect:/expenses";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id, RedirectAttributes redirect) {
        expenseService.delete(user.getId(), id);
        redirect.addFlashAttribute("success", "Expense deleted");
        return "redirect:/expenses";
    }

    private String showForm(UserPrincipal user, ExpenseRequest form, Long id, Model model) {
        model.addAttribute("expense", form);
        model.addAttribute("expenseId", id);
        model.addAttribute("categories", categoryService.findAll(user.getId(), CategoryType.EXPENSE));
        return "expenses/form";
    }
}
