package com.expensetracker.security;

import com.expensetracker.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads users by email for Spring Security's login process. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        return userRepository.findByEmailIgnoreCase(normalized)
                .map(UserPrincipal::from)
                // Spring Security turns this into a generic "bad credentials" error,
                // so the login page never reveals whether an email is registered.
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
