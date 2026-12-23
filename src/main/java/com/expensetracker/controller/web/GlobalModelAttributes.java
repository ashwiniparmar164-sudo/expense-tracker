package com.expensetracker.controller.web;

import com.expensetracker.config.MoneyFormatter;
import com.expensetracker.entity.PaymentMethod;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Values every page template needs. */
@ControllerAdvice(basePackages = "com.expensetracker.controller.web")
public class GlobalModelAttributes {

    private final MoneyFormatter money;

    public GlobalModelAttributes(MoneyFormatter money) {
        this.money = money;
    }

    /** Read by the chart scripts (via data attributes on body) to format amounts like the server does. */
    @ModelAttribute("currencyCode")
    public String currencyCode() {
        return money.getCode();
    }

    @ModelAttribute("currencyLocale")
    public String currencyLocale() {
        return money.getLocaleTag();
    }

    /** Used by the sidebar to highlight the active section. */
    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("paymentMethods")
    public PaymentMethod[] paymentMethods() {
        return PaymentMethod.values();
    }
}
