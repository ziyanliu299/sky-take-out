package com.sky.takeout.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Issues and verifies the tokens for the two roles in the design. */
@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlHours;

    public JwtService(@Value("${sky.jwt.secret}") String secret,
                      @Value("${sky.jwt.ttl-hours:24}") long ttlHours) {
        if (secret.length() < 32) {
            throw new IllegalArgumentException("sky.jwt.secret must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttlHours = ttlHours;
    }

    /** Token for a row of EMPLOYEE. */
    public String createEmployeeToken(Integer employeeId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("employeeId", employeeId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlHours * 3600)))
                .signWith(key)
                .compact();
    }

    /** Token for a row of CUSTOMER. */
    public String createCustomerToken(Integer customerId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("customerId", customerId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlHours * 3600)))
                .signWith(key)
                .compact();
    }

    public Claims claims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
