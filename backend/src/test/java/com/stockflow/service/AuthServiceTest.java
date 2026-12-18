package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.dto.LoginRequestDTO;
import com.stockflow.dto.LoginResponseDTO;
import com.stockflow.dto.RegisterRequestDTO;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.UserRepository;
import com.stockflow.security.JwtTokenService;
import com.stockflow.security.StockflowUserPrincipal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                authenticationManager, userRepository, roleRepository, passwordEncoder, jwtTokenService);
    }

    @Test
    void successfulLoginReturnsJwtAndEssentialUserInformation() {
        StockflowUserPrincipal principal =
                new StockflowUserPrincipal(12L, "operator", "operator@example.com", "hash", "STAFF", true);
        Authentication authenticated = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authenticated);
        when(jwtTokenService.createAccessToken(principal)).thenReturn("signed.jwt.token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(900L);

        LoginResponseDTO response = authService.login(new LoginRequestDTO("operator@example.com", "secret"));

        assertEquals(12L, response.getUserId());
        assertEquals("STAFF", response.getRoleName());
        assertEquals("signed.jwt.token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresInSeconds());
        assertTrue(java.util.Arrays.stream(LoginResponseDTO.class.getDeclaredFields())
                .noneMatch(field -> field.getName().toLowerCase().contains("password")));
    }

    @Test
    void invalidPasswordReturnsGenericAuthenticationFailure() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("password mismatch"));

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequestDTO("operator", "wrong")));

        assertEquals("Invalid username/email or password", exception.getMessage());
    }

    @Test
    void unknownUserReturnsTheSameGenericAuthenticationFailure() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("user missing"));

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequestDTO("missing", "secret")));

        assertEquals("Invalid username/email or password", exception.getMessage());
    }

    @Test
    void publicRegistrationAlwaysAssignsStaffAndStoresOnlyEncodedPassword() {
        Role staffRole = new Role();
        staffRole.setRoleId(3L);
        staffRole.setRoleName("STAFF");
        when(roleRepository.findByRoleNameIgnoreCase("STAFF")).thenReturn(Optional.of(staffRole));
        when(passwordEncoder.encode("long-enough-password")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setUserId(22L);
            return saved;
        });
        when(jwtTokenService.createAccessToken(any(StockflowUserPrincipal.class)))
                .thenReturn("staff.jwt.token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(900L);

        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("new-staff");
        request.setEmail("staff@example.com");
        request.setPassword("long-enough-password");

        LoginResponseDTO response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("STAFF", userCaptor.getValue().getRole().getRoleName());
        assertEquals("$2a$encoded", userCaptor.getValue().getPassword());
        assertEquals("STAFF", response.getRoleName());
        assertEquals("staff.jwt.token", response.getAccessToken());
    }

    @Test
    void registrationRejectsDuplicateUsernameOrEmail() {
        when(userRepository.existsByUsernameIgnoreCase("existing")).thenReturn(true);

        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("existing");
        request.setEmail("existing@example.com");
        request.setPassword("long-enough-password");

        assertThrows(BusinessRuleViolationException.class, () -> authService.register(request));
    }
}
