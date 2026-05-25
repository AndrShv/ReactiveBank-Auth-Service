package com.example.auth.util;

import com.example.auth.enums.Role;
import com.example.auth.metrics.JwtMetricsService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    private final JwtMetricsService jwtMetricsService;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expirationMs}")
    private long jwtExpirationMs;

    public JwtUtil(JwtMetricsService jwtMetricsService) {
        this.jwtMetricsService = jwtMetricsService;
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String email, UUID userId, List<Role> roles) {
        List<String> authorities = roles.stream()
                .map(Enum::name)
                .collect(Collectors.toList());

        String token = Jwts.builder()
                .setSubject(email)
                .claim("userId", userId.toString())
                .claim("authorities", authorities)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(getSigningKey())
                .compact();
        jwtMetricsService.incrementGenerated();
        return token;
    }

    public boolean validateToken(String token) {
        try {
            getClaims(token);
            jwtMetricsService.incrementValidated();
            return true;
        } catch (Exception e) {
            jwtMetricsService.incrementInvalid();
            System.out.println("JWT validation error: " + e.getMessage());
            return false;
        }
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();              
    }

    public String getEmailFromToken(String token) {
        return getClaims(token).getSubject();
    }

    public List<String> getAuthoritiesFromToken(String token) {
        Claims claims = getClaims(token);
        Object auth = claims.get("authorities");
        if (auth instanceof List<?>) {
            return ((List<?>) auth).stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    public UUID getUserIdFromToken(String token) {
        Claims claims = getClaims(token);
        String userId = claims.get("userId", String.class);
        return UUID.fromString(userId);
    }
}
