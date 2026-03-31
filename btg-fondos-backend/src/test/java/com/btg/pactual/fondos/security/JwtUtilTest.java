package com.btg.pactual.fondos.security;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", "01234567890123456789012345678901");
        ReflectionTestUtils.setField(jwtUtil, "expirationTime", 60000L);
    }

    @Test
    void shouldGenerateTokenWithExpectedClaims() {
        Client client = buildClient("client-1", "sergio@example.com");

        String token = jwtUtil.generateToken(client);
        Claims claims = jwtUtil.extractClaim(token, value -> value);

        assertThat(jwtUtil.extractUsername(token)).isEqualTo("sergio@example.com");
        assertThat(claims.get("clientId", String.class)).isEqualTo("client-1");
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
    }

    @Test
    void shouldValidateTokenForMatchingActiveUser() {
        String token = jwtUtil.generateToken(buildClient("client-1", "sergio@example.com"));
        UserDetails user = User.withUsername("sergio@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .build();

        assertThat(jwtUtil.validateToken(token, user)).isTrue();
    }

    @Test
    void shouldRejectTokenForDifferentOrDisabledUser() {
        String token = jwtUtil.generateToken(buildClient("client-1", "sergio@example.com"));
        UserDetails differentUser = User.withUsername("otro@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .build();
        UserDetails disabledUser = User.withUsername("sergio@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .disabled(true)
                .build();

        assertThat(jwtUtil.validateToken(token, differentUser)).isFalse();
        assertThat(jwtUtil.validateToken(token, disabledUser)).isFalse();
    }

    private Client buildClient(String id, String email) {
        return Client.builder()
                .id(id)
                .name("Sergio")
                .email(email)
                .password("encoded")
                .role(Role.USER)
                .active(true)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
