package com.expensetracker.service;

import com.expensetracker.dto.RegistrationRequest;
import com.expensetracker.entity.User;
import com.expensetracker.exception.DuplicateResourceException;
import com.expensetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryService categoryService;

    // A real encoder (low cost factor for speed) so the test proves the stored value is a valid BCrypt hash
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder, categoryService);
    }

    @Test
    void registerHashesPasswordNormalisesEmailAndCreatesDefaultCategories() {
        when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        User saved = userService.register(
                new RegistrationRequest("  Asha Rao ", "  Asha@Example.COM ", "Secret123", "Secret123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User stored = captor.getValue();
        assertThat(stored.getEmail()).isEqualTo("asha@example.com");
        assertThat(stored.getFullName()).isEqualTo("Asha Rao");
        assertThat(stored.getPassword()).isNotEqualTo("Secret123").startsWith("$2a$");
        assertThat(passwordEncoder.matches("Secret123", stored.getPassword())).isTrue();
        verify(categoryService).createDefaultCategories(saved);
    }

    @Test
    void registerRejectsDuplicateEmailWithoutSaving() {
        when(userRepository.existsByEmailIgnoreCase("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(
                new RegistrationRequest("Someone", "TAKEN@example.com", "Secret123", "Secret123")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any());
        verify(categoryService, never()).createDefaultCategories(any());
    }
}
