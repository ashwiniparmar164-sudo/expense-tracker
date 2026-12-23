package com.expensetracker.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * Formats amounts for display. Exposed to Thymeleaf as the bean "money":
 * {@code ${@money.format(expense.amount)}} renders e.g. "₹1,23,450.00".
 */
@Component("money")
public class MoneyFormatter {

    private final Locale locale;
    private final Currency currency;

    public MoneyFormatter(AppProperties properties) {
        this.locale = Locale.forLanguageTag(properties.currency().locale());
        this.currency = Currency.getInstance(properties.currency().code());
    }

    public String format(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(locale);
        format.setCurrency(currency);
        return format.format(amount == null ? BigDecimal.ZERO : amount);
    }

    public String getSymbol() {
        return currency.getSymbol(locale);
    }

    public String getCode() {
        return currency.getCurrencyCode();
    }

    public String getLocaleTag() {
        return locale.toLanguageTag();
    }
}
