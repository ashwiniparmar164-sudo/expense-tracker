package com.expensetracker.service;

import com.expensetracker.dto.RegistrationRequest;
import com.expensetracker.entity.User;
import com.expensetracker.exception.DuplicateResourceException;
import com.expensetracker.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryService categoryService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, CategoryService categoryService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryService = categoryService;
    }

    /**
     * Creates an account with a BCrypt-hashed password and the default categories.
     * Runs in one transaction: if creating the categories fails, the user is not saved either.
     */
    @Transactional
    public User register(RegistrationRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("email", "An account with this email already exists");
        }
        User user = new User(request.getFullName().trim(), email, passwordEncoder.encode(request.getPassword()));
        User saved = userRepository.save(user);
        categoryService.createDefaultCategories(saved);
        log.info("Registered new user id={}", saved.getId());
        return saved;
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
