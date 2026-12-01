package honzacode.semester_assignment.auth;

import honzacode.semester_assignment.auth.dto.LoginRequest;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerNormalizesEmailAndReturnsOnlyPublicUserFields() {
        RegisterRequest request = new RegisterRequest("  ADA@Example.com  ", "correct-password-123");
        when(userRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-value");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(request);

        assertEquals("ada@example.com", response.email());
        assertEquals(UserRole.CASHIER, response.role());
        verify(userRepository).existsByEmailIgnoreCase("ada@example.com");
        verify(passwordEncoder).encode(request.password());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> authService.register(new RegisterRequest("ADA@example.com", "correct-password-123")));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void passwordLimitIsMeasuredInUtf8Bytes() {
        String exactly72Bytes = "é".repeat(36);
        when(userRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode(exactly72Bytes)).thenReturn("encoded-value");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(new RegisterRequest("ada@example.com", exactly72Bytes));

        String exceeds72Bytes = "é".repeat(37);
        assertThrows(BadRequestException.class,
                () -> authService.register(new RegisterRequest("ada@example.com", exceeds72Bytes)));
    }

    @Test
    void loginRejectsUnknownDisabledAndIncorrectCredentials() {
        User disabledUser = mock(User.class);
        when(disabledUser.isEnabled()).thenReturn(false);
        User enabledUser = mock(User.class);
        when(enabledUser.isEnabled()).thenReturn(true);
        when(enabledUser.getPasswordHash()).thenReturn("stored-hash");
        when(userRepository.findByEmailIgnoreCase("disabled@example.com")).thenReturn(Optional.of(disabledUser));
        when(userRepository.findByEmailIgnoreCase("enabled@example.com")).thenReturn(Optional.of(enabledUser));
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.matches("wrong-password-123", "stored-hash")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> authService.login(
                new LoginRequest("missing@example.com", "wrong-password-123")));
        assertThrows(UnauthorizedException.class, () -> authService.login(
                new LoginRequest("disabled@example.com", "wrong-password-123")));
        assertThrows(UnauthorizedException.class, () -> authService.login(
                new LoginRequest("enabled@example.com", "wrong-password-123")));
        verify(passwordEncoder).matches("wrong-password-123", "stored-hash");
    }

    @Test
    void loginIssuesBearerTokenForValidCredentials() {
        User user = mock(User.class);
        when(user.isEnabled()).thenReturn(true);
        when(user.getEmail()).thenReturn("ada@example.com");
        when(user.getPasswordHash()).thenReturn("stored-hash");
        when(userRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password-123", "stored-hash")).thenReturn(true);
        when(jwtService.createToken("ada@example.com")).thenReturn("signed-token");
        when(jwtService.getExpirationSeconds()).thenReturn(900L);

        var response = authService.login(new LoginRequest(" ADA@example.com ", "correct-password-123"));

        assertEquals("signed-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900, response.expiresIn());
    }
}
