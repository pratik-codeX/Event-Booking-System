/*
If userRepository.existsByEmail(email) returns true, 
should AuthService call userRepository.save()? Why or why not?
*/

package com.incubyte.ticketbooking.auth;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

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
void shouldRejectRegistrationWhenEmailAlreadyExists() {

    // Arrange
    String email = "test@example.com";
    String password = "Password@123";

    RegisterRequest request = new RegisterRequest(email, password);

    when(userRepository.existsByEmail(email)).thenReturn(true);

    // Act & Assert
    assertThrows(
        EmailAlreadyRegisteredException.class,
        () -> authService.register(request)
    );

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
