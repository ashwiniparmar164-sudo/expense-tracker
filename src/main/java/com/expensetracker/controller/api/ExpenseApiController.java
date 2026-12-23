package com.expensetracker.controller.api;

import com.expensetracker.dto.ExpenseFilter;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.dto.PageResponse;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST API for expenses.
 * <pre>
 * GET    /api/expenses?keyword=&categoryId=&paymentMethod=&from=&to=&page=0&size=10&sort=amount,desc
 * GET    /api/expenses/{id}
 * POST   /api/expenses
 * PUT    /api/expenses/{id}
 * DELETE /api/expenses/{id}
 * </pre>
 */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseApiController {

    private final ExpenseService expenseService;

    public ExpenseApiController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public PageResponse<ExpenseResponse> list(@AuthenticationPrincipal UserPrincipal user,
                                              ExpenseFilter filter,
                                              @PageableDefault(size = 10, sort = "date", direction = Sort.Direction.DESC)
                                              Pageable pageable) {
        return PageResponse.from(expenseService.search(user.getId(), filter, pageable));
    }

    @GetMapping("/{id}")
    public ExpenseResponse get(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return expenseService.findById(user.getId(), id);
    }

    @PostMapping
    public ResponseEntity<ExpenseResponse> create(@AuthenticationPrincipal UserPrincipal user,
                                                  @Valid @RequestBody ExpenseRequest request) {
        ExpenseResponse created = expenseService.create(user.getId(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@AuthenticationPrincipal UserPrincipal user,
                                  @PathVariable Long id,
                                  @Valid @RequestBody ExpenseRequest request) {
        return expenseService.update(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        expenseService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
