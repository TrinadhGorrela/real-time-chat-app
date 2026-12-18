package com.chatapp.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {

    private static final long TOKEN_TTL_MS = 1000L * 60 * 60 * 10;
    private static final long FILE_TOKEN_TTL_MS = 1000L * 60 * 60;

    private static final String TOKEN_TYPE_CLAIM = "typ";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String FILE_TOKEN_TYPE = "file";

    @Value("${jwt.secret}")
    private String secret;

    @PostConstruct
    private void validateSecret() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is not configured. Set the JWT_SECRET environment variable."
            );
        }
    }

    public String generateToken(String userName) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(TOKEN_TYPE_CLAIM, ACCESS_TOKEN_TYPE);
        return createToken(claims, userName, TOKEN_TTL_MS);
    }

    public String generateFileToken(String email, String filename) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(TOKEN_TYPE_CLAIM, FILE_TOKEN_TYPE);
        claims.put("file", filename);
        return createToken(claims, email, FILE_TOKEN_TTL_MS);
    }

    private String createToken(Map<String, Object> claims, String subject, long ttlMillis) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + ttlMillis))
                .signWith(getSignKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    private Key getSignKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder().setSigningKey(getSignKey()).build().parseClaimsJws(token).getBody();
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public boolean validateToken(String token, String username) {
        Claims claims = extractAllClaims(token);
        String extractedUsername = claims.getSubject();
        String tokenType = claims.get(TOKEN_TYPE_CLAIM, String.class);
        return ACCESS_TOKEN_TYPE.equals(tokenType)
                && extractedUsername != null
                && extractedUsername.equalsIgnoreCase(username)
                && !claims.getExpiration().before(new Date());
    }

    public boolean isTokenValid(String token) {
        Claims claims = extractAllClaims(token);
        String tokenType = claims.get(TOKEN_TYPE_CLAIM, String.class);
        return ACCESS_TOKEN_TYPE.equals(tokenType)
                && !claims.getExpiration().before(new Date());
    }

    public boolean validateFileToken(String token, String filename) {
        Claims claims = extractAllClaims(token);
        String tokenType = claims.get(TOKEN_TYPE_CLAIM, String.class);
        String tokenFilename = claims.get("file", String.class);
        return FILE_TOKEN_TYPE.equals(tokenType)
                && filename != null
                && filename.equals(tokenFilename)
                && !claims.getExpiration().before(new Date());
    }
}
