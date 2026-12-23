package com.expensetracker.controller.api;

import com.expensetracker.dto.IncomeFilter;
import com.expensetracker.dto.IncomeRequest;
import com.expensetracker.dto.IncomeResponse;
import com.expensetracker.dto.PageResponse;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.IncomeService;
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

@RestController
@RequestMapping("/api/incomes")
public class IncomeApiController {

    private final IncomeService incomeService;

    public IncomeApiController(IncomeService incomeService) {
        this.incomeService = incomeService;
    }

    @GetMapping
    public PageResponse<IncomeResponse> list(@AuthenticationPrincipal UserPrincipal user,
                                             IncomeFilter filter,
                                             @PageableDefault(size = 10, sort = "date", direction = Sort.Direction.DESC)
                                             Pageable pageable) {
        return PageResponse.from(incomeService.search(user.getId(), filter, pageable));
    }

    @GetMapping("/{id}")
    public IncomeResponse get(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return incomeService.findById(user.getId(), id);
    }

    @PostMapping
    public ResponseEntity<IncomeResponse> create(@AuthenticationPrincipal UserPrincipal user,
                                                 @Valid @RequestBody IncomeRequest request) {
        IncomeResponse created = incomeService.create(user.getId(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public IncomeResponse update(@AuthenticationPrincipal UserPrincipal user,
                                 @PathVariable Long id,
                                 @Valid @RequestBody IncomeRequest request) {
        return incomeService.update(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        incomeService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
