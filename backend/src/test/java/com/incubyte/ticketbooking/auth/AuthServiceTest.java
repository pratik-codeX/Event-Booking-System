/*
If userRepository.existsByEmail(email) returns true, 
should AuthService call userRepository.save()? Why or why not?
*/

package com.incubyte.ticketbooking.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.incubyte.ticketbooking.user.UserRepository;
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

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest 
{

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

   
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
}
