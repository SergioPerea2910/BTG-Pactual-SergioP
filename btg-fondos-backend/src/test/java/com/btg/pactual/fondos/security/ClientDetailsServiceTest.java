package com.btg.pactual.fondos.security;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientDetailsServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private ClientDetailsService clientDetailsService;

    @Test
    void shouldReturnUserDetailsForExistingClient() {
        Client client = Client.builder()
                .id("client-1")
                .name("Sergio")
                .email("sergio@example.com")
                .password("encoded")
                .role(Role.USER)
                .active(true)
                .activeSubscriptions(new ArrayList<>())
                .build();

        when(clientRepository.findByEmailIgnoreCase("sergio@example.com")).thenReturn(Optional.of(client));

        ClientUserDetails details = (ClientUserDetails) clientDetailsService.loadUserByUsername("sergio@example.com");

        assertThat(details.getUsername()).isEqualTo("sergio@example.com");
        assertThat(details.getClient()).isEqualTo(client);
    }

    @Test
    void shouldThrowWhenClientDoesNotExist() {
        when(clientRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientDetailsService.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Client not found with email: missing@example.com");
    }
}
