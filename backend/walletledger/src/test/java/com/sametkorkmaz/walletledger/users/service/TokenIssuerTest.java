package com.sametkorkmaz.walletledger.users.service;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.config.JwtConfig;
import com.sametkorkmaz.walletledger.users.config.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenIssuerTest {
    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLXVuaXQtdGVzdHMtb25seSE=";
    private static final Clock clock = Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);
    private static final JwtProperties jwtProperties = new JwtProperties(SECRET, Duration.ofMinutes(15));
    private static final TokenIssuer tokenIssuer = new TokenIssuer(new JwtConfig().jwtEncoder(jwtProperties), jwtProperties, clock);
    private static final UserId USER = UserId.of(UUID.randomUUID());

    public NimbusJwtDecoder decoder(String secret, Clock clock) {
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        SecretKey secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        NimbusJwtDecoder nimbusJwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator validator = new JwtTimestampValidator();
        validator.setClock(clock);
        nimbusJwtDecoder.setJwtValidator(validator);
        return nimbusJwtDecoder;
    }

    @Test
    void hasSubUserIdAndIssuerWallet() {
        String jwt = tokenIssuer.issue(USER);
        NimbusJwtDecoder decoder = decoder(SECRET, clock);
        Jwt decoded = decoder.decode(jwt);
        assertThat(decoded.getSubject()).isEqualTo(USER.toString());
        assertThat(decoded.getClaimAsString("iss")).isEqualTo("wallet");
    }

    @Test
    void expiresAfter15Min() {
        String jwt = tokenIssuer.issue(USER);
        NimbusJwtDecoder decoder = decoder(SECRET, clock);
        Jwt decoded = decoder.decode(jwt);
        assertThat(decoded.getExpiresAt()).isEqualTo(clock.instant().plus(15, ChronoUnit.MINUTES));
    }

    @Test
    void throwsJwtExceptionForDifferentSecretDecoder() {
        String jwt = tokenIssuer.issue(USER);
        NimbusJwtDecoder decoder = decoder("YW5vdGhlci1zZWNyZXQtZm9yLXVuaXQtdGVzdHMtMzI=", clock);
        assertThatThrownBy(() -> decoder.decode(jwt))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("Invalid signature");
    }

    @Test
    void throwsJwtExceptionWhenTokenIsExpired() {
        String jwt = tokenIssuer.issue(USER);
        NimbusJwtDecoder decoder = decoder(SECRET, Clock.offset(clock, Duration.ofMinutes(20)));
        assertThatThrownBy(() -> decoder.decode(jwt))
                .isInstanceOf(JwtValidationException.class);
    }

    @Test
    void claimsAreIssSubIatExp() {
        String jwt = tokenIssuer.issue(USER);
        NimbusJwtDecoder decoder = decoder(SECRET, clock);
        Jwt decoded = decoder.decode(jwt);
        assertThat(decoded.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp");
    }
}
