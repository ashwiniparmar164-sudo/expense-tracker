package com.expensetracker.controller.web;

import com.expensetracker.dto.IncomeFilter;
import com.expensetracker.dto.IncomeRequest;
import com.expensetracker.dto.IncomeResponse;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.CategoryService;
import com.expensetracker.service.IncomeService;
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

@Controller
@RequestMapping("/income")
public class IncomeController {

    private final IncomeService incomeService;
    private final CategoryService categoryService;
    private final Clock clock;

    public IncomeController(IncomeService incomeService, CategoryService categoryService, Clock clock) {
        this.incomeService = incomeService;
        this.categoryService = categoryService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserPrincipal user,
                       @ModelAttribute("filter") IncomeFilter filter,
                       BindingResult ignoredInvalidFilterValues, // malformed values are dropped, not fatal
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "date") String sort,
                       @RequestParam(defaultValue = "desc") String dir,
                       Model model) {
        ListParams params = new ListParams("/income", page, size, sort, dir)
                .filter("keyword", filter.getKeyword())
                .filter("categoryId", filter.getCategoryId())
                .filter("from", filter.getFrom())
                .filter("to", filter.getTo());

        Page<IncomeResponse> incomes;
        BigDecimal total;
        try {
            incomes = incomeService.search(user.getId(), filter, params.toPageable());
            total = incomeService.totalAmount(user.getId(), filter);
        } catch (BusinessRuleException ex) {
            model.addAttribute("filterError", ex.getMessage());
            incomes = Page.empty(params.toPageable());
            total = BigDecimal.ZERO;
        }

        model.addAttribute("incomes", incomes);
        model.addAttribute("filteredTotal", total);
        model.addAttribute("params", params);
        model.addAttribute("categories", categoryService.findAll(user.getId(), CategoryType.INCOME));
        return "income/list";
    }

    @GetMapping("/new")
    public String createForm(@AuthenticationPrincipal UserPrincipal user, Model model) {
        IncomeRequest form = new IncomeRequest();
        form.setIncomeDate(LocalDate.now(clock));
        return showForm(user, form, null, model);
    }

    @PostMapping
    public String create(@AuthenticationPrincipal UserPrincipal user,
                         @Valid @ModelAttribute("income") IncomeRequest form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(user, form, null, model);
        }
        try {
            incomeService.create(user.getId(), form);
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return showForm(user, form, null, model);
        }
        redirect.addFlashAttribute("success", "Income \"" + form.getSource().trim() + "\" added");
        return "redirect:/income";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id, Model model) {
        return showForm(user, incomeService.findById(user.getId(), id).toRequest(), id, model);
    }

    @PostMapping("/{id}")
    public String update(@AuthenticationPrincipal UserPrincipal user,
                         @PathVariable Long id,
                         @Valid @ModelAttribute("income") IncomeRequest form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(user, form, id, model);
        }
        try {
            incomeService.update(user.getId(), id, form);
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return showForm(user, form, id, model);
        }
        redirect.addFlashAttribute("success", "Income updated");
        return "redirect:/income";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id, RedirectAttributes redirect) {
        incomeService.delete(user.getId(), id);
        redirect.addFlashAttribute("success", "Income deleted");
        return "redirect:/income";
    }

    private String showForm(UserPrincipal user, IncomeRequest form, Long id, Model model) {
        model.addAttribute("income", form);
        model.addAttribute("incomeId", id);
        model.addAttribute("categories", categoryService.findAll(user.getId(), CategoryType.INCOME));
        return "income/form";
    }
}
