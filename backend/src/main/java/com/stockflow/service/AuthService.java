package com.stockflow.service;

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
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    public LoginResponseDTO login(LoginRequestDTO request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername().trim(), request.getPassword()));
            StockflowUserPrincipal principal = (StockflowUserPrincipal) authentication.getPrincipal();
            return createResponse(principal, "Login successful");
        } catch (AuthenticationException exception) {
            throw new BadCredentialsException("Invalid username/email or password");
        }
    }

    @Transactional
    public LoginResponseDTO register(RegisterRequestDTO request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)
                || userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleViolationException("Username or email is already in use");
        }

        Role staffRole = roleRepository.findByRoleNameIgnoreCase("STAFF")
                .orElseThrow(() -> new IllegalStateException(
                        "The required STAFF role is missing from the roles table"));
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(staffRole);
        user.setIsActive(true);
        User savedUser = userRepository.save(user);
        return createResponse(StockflowUserPrincipal.from(savedUser), "Registration successful");
    }

    private LoginResponseDTO createResponse(StockflowUserPrincipal principal, String message) {
        LoginResponseDTO response = new LoginResponseDTO();
        response.setUserId(principal.getUserId());
        response.setUsername(principal.getUsername());
        response.setEmail(principal.getEmail());
        response.setRoleName(principal.getRoleName());
        response.setMessage(message);
        response.setAccessToken(jwtTokenService.createAccessToken(principal));
        response.setTokenType("Bearer");
        response.setExpiresInSeconds(jwtTokenService.getExpirationSeconds());
        return response;
    }
}
