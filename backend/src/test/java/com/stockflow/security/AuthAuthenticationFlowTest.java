package com.stockflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.stockflow.dto.LoginRequestDTO;
import com.stockflow.dto.LoginResponseDTO;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.UserRepository;
import com.stockflow.service.AuthService;
import java.util.Optional;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class AuthAuthenticationFlowTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        StockflowUserDetailsService userDetailsService =
                new StockflowUserDetailsService(userRepository);
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        AuthenticationManager authenticationManager = new ProviderManager(provider);

        SecretKey secretKey = new SecretKeySpec(new byte[32], "HmacSHA256");
        JwtEncoder jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        jwtDecoder = new SecurityConfiguration().jwtDecoder(secretKey);
        JwtTokenService jwtTokenService = new JwtTokenService(jwtEncoder, 900L);
        authService = new AuthService(
                authenticationManager, userRepository, roleRepository, passwordEncoder, jwtTokenService);
    }

    @Test
    void bcryptCredentialsAuthenticateAndProduceAValidSignedJwt() {
        User user = user("ADMIN", true);
        user.setPassword(passwordEncoder.encode("correct-password"));
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(
                "admin@example.com", "admin@example.com")).thenReturn(Optional.of(user));

        LoginResponseDTO response =
                authService.login(new LoginRequestDTO("admin@example.com", "correct-password"));

        var claims = jwtDecoder.decode(response.getAccessToken());
        assertEquals(44L, ((Number) claims.getClaim("userId")).longValue());
        assertEquals("ADMIN", claims.getClaimAsString("role"));
        assertEquals("admin", response.getUsername());
        assertEquals(3, response.getAccessToken().split("\\.").length);
    }

    @Test
    void incorrectPasswordAndUnknownUserAreBothRejected() {
        User user = user("STAFF", true);
        user.setPassword(passwordEncoder.encode("correct-password"));
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("staff", "staff"))
                .thenReturn(Optional.of(user));
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("missing", "missing"))
                .thenReturn(Optional.empty());

        BadCredentialsException wrongPassword = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequestDTO("staff", "wrong-password")));
        BadCredentialsException unknownUser = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequestDTO("missing", "wrong-password")));

        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    void disabledUserCannotAuthenticate() {
        User user = user("STAFF", false);
        user.setPassword(passwordEncoder.encode("correct-password"));
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("staff", "staff"))
                .thenReturn(Optional.of(user));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequestDTO("staff", "correct-password")));
    }

    @Test
    void encoderStoresBcryptHashesRatherThanPlainText() {
        String encoded = passwordEncoder.encode("correct-password");

        assertTrue(encoded.startsWith("$2"));
        assertTrue(passwordEncoder.matches("correct-password", encoded));
    }

    private User user(String roleName, boolean active) {
        Role role = new Role();
        role.setRoleName(roleName);
        User user = new User();
        user.setUserId(44L);
        user.setUsername(roleName.equals("ADMIN") ? "admin" : "staff");
        user.setEmail(roleName.equals("ADMIN") ? "admin@example.com" : "staff@example.com");
        user.setRole(role);
        user.setIsActive(active);
        return user;
    }
}
