package com.expensetracker.validation;

import com.expensetracker.dto.RegistrationRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Bean Validation rules on the registration form, including the custom @PasswordMatches constraint. */
class RegistrationValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void validRequestHasNoViolations() {
        RegistrationRequest request = new RegistrationRequest("Asha Rao", "asha@example.com", "Secret123", "Secret123");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void mismatchedPasswordsAreReportedOnConfirmField() {
        RegistrationRequest request = new RegistrationRequest("Asha Rao", "asha@example.com", "Secret123", "Secret999");

        Set<ConstraintViolation<RegistrationRequest>> violations = validator.validate(request);

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath().toString()).isEqualTo("confirmPassword");
    }

    @Test
    void weakPasswordAndBadEmailAreRejected() {
        RegistrationRequest request = new RegistrationRequest("A", "not-an-email", "password", "password");

        Set<ConstraintViolation<RegistrationRequest>> violations = validator.validate(request);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("fullName", "email", "password");
    }
}
