package com.incubyte.ticketbooking.auth;

import com.incubyte.ticketbooking.auth.dto.LoginRequest;
import com.incubyte.ticketbooking.auth.dto.RegisterRequest;
import com.incubyte.ticketbooking.user.Role;
import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public void register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered");
        }

        String encodedPassword =
                passwordEncoder.encode(request.password());

        User user = new User(
                request.email(),
                encodedPassword,
                Role.USER
        );

        userRepository.save(user);

    }

    public String login(LoginRequest request) {

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new InvalidCredentialsException("Invalid email or password"));

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getPassword()
        );

        if (!passwordMatches) 
        {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        return jwtService.generateToken(
        user.getId(),
        user.getRole().name()
        );

    }
}