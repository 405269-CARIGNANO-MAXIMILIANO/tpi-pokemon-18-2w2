package ar.edu.utn.frc.tup.piii.services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Utility component for generating, parsing and validating JWT tokens.
 */
@Slf4j
@Component
public class JwtUtil {

    /**
     * Base64-encoded HMAC-SHA256 signing secret loaded from application properties.
     */
    @Value("${jwt.secret}")
    private String secret;

    /**
     * Token validity duration in milliseconds loaded from application properties.
     */
    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    /**
     * Generates a signed JWT token for the given username.
     *
     * @param username the subject to embed in the token
     * @return the compact JWT string
     */
    public String generateToken(String username) {
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extracts the username (subject) from a JWT token.
     *
     * @param token the compact JWT string
     * @return the username embedded as the subject claim
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Validates a JWT token against the given UserDetails.
     *
     * @param token       the compact JWT string
     * @param userDetails the loaded user details to validate against
     * @return true if the token is valid, not expired, and matches the user
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Checks whether a JWT token has expired.
     *
     * @param token the compact JWT string
     * @return true if the token expiration date is in the past
     */
    public boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
