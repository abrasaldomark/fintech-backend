package com.devmarkabrasaldo.api.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

// @Component tells Spring: "Hey, I built a custom tool here! Please create an instance of it and manage it for me!"
// This allows Spring to automatically pass it into our AuthService and JwtAuthenticationFilter for us.
@Component
public class JwtUtil {

    private final String SECRET = "MySuperSecretKeyForFintechApp12345!@#";
    private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes());

    // 15 Minutes for standard API calls
    private final long ACCESS_TOKEN_EXPIRATION = 1000 * 60 * 15;

    // 7 Days for background refreshing
    private final long REFRESH_TOKEN_EXPIRATION = 1000 * 60 * 60 * 24 * 7;


    public String generateAccessToken(String email) {
        return buildToken(email, ACCESS_TOKEN_EXPIRATION);
    }

    public String generateRefreshToken(String email) {
        return buildToken(email, REFRESH_TOKEN_EXPIRATION);
    }

    // A private helper that does the actual math
    private String buildToken(String email, long expirationTime) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(key)
                .compact();
    }


    public String extractEmail(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            extractEmail(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
