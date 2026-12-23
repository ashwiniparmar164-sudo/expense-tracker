package com.expensetracker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Type-safe binding of the "app.*" settings in application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Currency currency, Demo demo) {

    public record Currency(@DefaultValue("INR") String code, @DefaultValue("en-IN") String locale) {
    }

    public record Demo(@DefaultValue("false") boolean enabled, String email, String password) {
    }
}
