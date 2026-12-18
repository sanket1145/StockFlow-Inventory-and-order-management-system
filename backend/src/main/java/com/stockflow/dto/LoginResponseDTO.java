package com.stockflow.dto;

/**
 * Response DTO returned after user login without exposing password credentials.
 */
public class LoginResponseDTO {

    private Long userId;
    private String username;
    private String email;
    private String roleName;
    private String message;
    private String accessToken;
    private String tokenType;
    private long expiresInSeconds;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(Long userId, String username, String email, String roleName, String message) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.roleName = roleName;
        this.message = message;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }
}
