package com.incubyte.ticketbooking.auth;

import com.incubyte.ticketbooking.auth.dto.RegisterRequest;
import com.incubyte.ticketbooking.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered"
            );
        }

        // Remaining registration behavior will be added next.
    }
}