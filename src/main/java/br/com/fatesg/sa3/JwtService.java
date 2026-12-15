package br.com.fatesg.sa3;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

public final class JwtService {
    private final SecretKey key;
    public JwtService(String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalArgumentException("JWT_SECRET deve possuir ao menos 32 bytes");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    public String issue(String username, Role role, long lifetimeSeconds) {
        Instant now = Instant.now();
        return Jwts.builder().subject(username).claim("role", role.name())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(lifetimeSeconds)))
                .signWith(key).compact();
    }
    public Identity validate(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) throw new IllegalArgumentException("JWT sem subject");
        return new Identity(subject, Role.fromClaim(claims.get("role", String.class)));
    }
    public record Identity(String username, Role role) {}
}