package ar.edu.utn.frc.tup.piii.utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private String secret;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        // Generate a valid HMAC-SHA256 key and base64-encode it
        SecretKey key = Keys.hmacShaKeyFor(new byte[32]);
        secret = Encoders.BASE64.encode(key.getEncoded());
        ReflectionTestUtils.setField(jwtUtil, "secret", secret);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L); // 1 hour
    }

    @Test
    void generateToken_returnsNonEmptyToken() {
        String token = jwtUtil.generateToken("ash");
        assertThat(token).isNotBlank();
    }

    @Test
    void extractUsername_returnsCorrectUsername() {
        String token = jwtUtil.generateToken("ash");
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("ash");
    }

    @Test
    void isTokenExpired_freshToken_returnsFalse() {
        String token = jwtUtil.generateToken("ash");
        assertThat(jwtUtil.isTokenExpired(token)).isFalse();
    }

    @Test
    void isTokenValid_matchingUser_notExpired_returnsTrue() {
        String token = jwtUtil.generateToken("ash");
        UserDetails userDetails = User.withUsername("ash")
                .password("pass").authorities(Collections.emptyList()).build();
        assertThat(jwtUtil.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValid_differentUsername_returnsFalse() {
        String token = jwtUtil.generateToken("ash");
        UserDetails userDetails = User.withUsername("misty")
                .password("pass").authorities(Collections.emptyList()).build();
        assertThat(jwtUtil.isTokenValid(token, userDetails)).isFalse();
    }

    @Test
    void isTokenExpired_expiredToken_throwsExpiredJwtException() {
        // JJWT throws ExpiredJwtException when parsing a token that is already expired
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -1000L);
        String token = jwtUtil.generateToken("ash");
        // The library rejects expired tokens at parse time, so we verify the exception
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jwtUtil.isTokenExpired(token))
                .isInstanceOf(io.jsonwebtoken.ExpiredJwtException.class);
    }

    @Test
    void isTokenValid_expiredToken_throwsExpiredJwtException() {
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -1000L);
        String token = jwtUtil.generateToken("ash");
        UserDetails userDetails = User.withUsername("ash")
                .password("pass").authorities(Collections.emptyList()).build();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jwtUtil.isTokenValid(token, userDetails))
                .isInstanceOf(io.jsonwebtoken.ExpiredJwtException.class);
    }
}
