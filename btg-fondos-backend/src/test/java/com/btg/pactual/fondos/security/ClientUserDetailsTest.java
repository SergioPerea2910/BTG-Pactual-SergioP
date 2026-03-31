package com.btg.pactual.fondos.security;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class ClientUserDetailsTest {

    @Test
    void shouldExposeAuthoritiesAndEnabledStatus() {
        Client activeClient = Client.builder()
                .id("client-1")
                .email("sergio@example.com")
                .password("encoded")
                .role(Role.ADMIN)
                .active(true)
                .activeSubscriptions(new ArrayList<>())
                .build();

        ClientUserDetails details = new ClientUserDetails(activeClient);

        assertThat(details.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getUsername()).isEqualTo("sergio@example.com");
        assertThat(details.getPassword()).isEqualTo("encoded");
        assertThat(details.isAccountNonExpired()).isTrue();
        assertThat(details.isAccountNonLocked()).isTrue();
        assertThat(details.isCredentialsNonExpired()).isTrue();
    }

    @Test
    void shouldTreatNullAsEnabledAndFalseAsDisabled() {
        Client nullActiveClient = Client.builder()
                .email("null@example.com")
                .password("encoded")
                .role(Role.USER)
                .active(null)
                .activeSubscriptions(new ArrayList<>())
                .build();
        Client disabledClient = Client.builder()
                .email("disabled@example.com")
                .password("encoded")
                .role(Role.USER)
                .active(false)
                .activeSubscriptions(new ArrayList<>())
                .build();

        assertThat(new ClientUserDetails(nullActiveClient).isEnabled()).isTrue();
        assertThat(new ClientUserDetails(disabledClient).isEnabled()).isFalse();
    }
}
