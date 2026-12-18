package com.stockflow.security;

import org.springframework.security.oauth2.jwt.Jwt;

public final class JwtPrincipalUtil {

    private JwtPrincipalUtil() {
    }

    public static Long getUserId(Jwt jwt) {
        Object claim = jwt.getClaims().get("userId");
        if (!(claim instanceof Number userId) || userId.longValue() <= 0) {
            throw new IllegalStateException("Authenticated token is missing a valid user ID");
        }
        return userId.longValue();
    }
}
