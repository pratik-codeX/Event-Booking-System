/*
If userRepository.existsByEmail(email) returns true, 
should AuthService call userRepository.save()? Why or why not?
*/

package com.incubyte.ticketbooking.auth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.incubyte.ticketbooking.user.UserRepository;
import com.incubyte.ticketbooking.auth.dto.LoginRequest;
import com.incubyte.ticketbooking.auth.dto.RegisterRequest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.Role;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest 
{

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Mock
    private JwtService jwtService;

   
@Test
void shouldRegisterUserWithHashedPasswordAndDefaultUserRole() {
    // Arrange
    String email = "newuser@example.com";
    String rawPassword = "Password@123";
    String hashedPassword = "hashed-password";

    RegisterRequest request = new RegisterRequest(email, rawPassword);

    when(userRepository.existsByEmail(email)).thenReturn(false);
    when(passwordEncoder.encode(rawPassword)).thenReturn(hashedPassword);

    // Act
    authService.register(request);

    // Assert
    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

    verify(passwordEncoder).encode(rawPassword);
    verify(userRepository).save(userCaptor.capture());

    User savedUser = userCaptor.getValue();

    assertEquals(email, savedUser.getEmail());
    assertEquals(hashedPassword, savedUser.getPassword());
    assertEquals(Role.USER, savedUser.getRole());
}

    @Test
    void shouldLoginSuccessfullyWithValidCredentials() {
        String email = "test@gmail.com";
        String rawPassword = "password123";
        String hashedPassword = "$2a$10$hashedPassword";

        User user = new User(email, hashedPassword, Role.USER);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(rawPassword, hashedPassword))
                .thenReturn(true);

        assertDoesNotThrow(() ->
                authService.login(new LoginRequest(email, rawPassword))
        );

        verify(passwordEncoder).matches(rawPassword, hashedPassword);
    }

    @Test
    void shouldThrowExceptionWhenEmailDoesNotExist() {
        String email = "unknown@gmail.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest(email, "password123");

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(request));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldThrowExceptionWhenPasswordIsIncorrect() {
        String email = "test@gmail.com";
        String rawPassword = "wrongpass123";
        String hashedPassword = "$2a$10$hashedPassword";

        User user = new User(email, hashedPassword, Role.USER);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(rawPassword, hashedPassword))
                .thenReturn(false);

        LoginRequest request = new LoginRequest(email, rawPassword);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(request));

        verify(passwordEncoder).matches(rawPassword, hashedPassword);
    }

    @Test
    void shouldReturnTokenWhenLoginIsSuccessful() {
        String email = "test@gmail.com";
        String rawPassword = "password123";
        String hashedPassword = "$2a$10$hashedPassword";
        String expectedToken = "generated-jwt-token";

        User user = new User(email, hashedPassword, Role.USER);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(rawPassword, hashedPassword))
                .thenReturn(true);

        when(jwtService.generateToken(user.getId(), "USER"))
                .thenReturn(expectedToken);

        String actualToken = authService.login(
                new LoginRequest(email, rawPassword)
        );

        assertEquals(expectedToken, actualToken);

        verify(passwordEncoder).matches(rawPassword, hashedPassword);
        verify(jwtService).generateToken(user.getId(), "USER");
    }

    @Test
    void shouldNotSaveUserWhenEmailAlreadyExists() {
        String email = "existing@gmail.com";

        RegisterRequest request =
                new RegisterRequest(email, "Password@123");

        when(userRepository.existsByEmail(email))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> authService.register(request)
        );

        verify(userRepository).existsByEmail(email);
        verifyNoInteractions(passwordEncoder);
        verify(userRepository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.any(User.class));
    }
}
