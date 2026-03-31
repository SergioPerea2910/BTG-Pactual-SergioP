package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.auth.AuthResponse;
import com.btg.pactual.fondos.dto.auth.LoginRequest;
import com.btg.pactual.fondos.dto.auth.RegisterRequest;
import com.btg.pactual.fondos.dto.common.MessageResponse;
import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthController authController;

    @Test
    void shouldLoginUsingNormalizedEmail() {
        Client client = buildClient("client-1", "sergio@example.com", true);
        when(clientRepository.findByEmailIgnoreCase("sergio@example.com")).thenReturn(Optional.of(client));
        when(jwtUtil.generateToken(client)).thenReturn("jwt-token");

        AuthResponse response = authController.login(new LoginRequest(" SERGIO@EXAMPLE.COM ", "Secret123"));

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(clientRepository).findByEmailIgnoreCase("sergio@example.com");
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.email()).isEqualTo("sergio@example.com");
        assertThat(response.bootstrapAdmin()).isTrue();
    }

    @Test
    void shouldRegisterUserWithInitialBalanceAndUserRole() {
        when(clientRepository.existsByEmailIgnoreCase("nuevo@example.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass1")).thenReturn("encoded-pass");

        MessageResponse response = authController.register(
                new RegisterRequest(" Sergio Perea ", " NUEVO@example.com ", "+573001112233", "SecurePass1")
        );

        assertThat(response.message()).isEqualTo("Usuario registrado exitosamente");

        ArgumentCaptor<Client> clientCaptor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(clientCaptor.capture());
        assertThat(clientCaptor.getValue().getEmail()).isEqualTo("nuevo@example.com");
        assertThat(clientCaptor.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(clientCaptor.getValue().getBalance()).isEqualTo(500000.0);
        assertThat(clientCaptor.getValue().getBootstrapAdmin()).isFalse();
    }

    @Test
    void shouldRejectRegisterWhenEmailAlreadyExists() {
        when(clientRepository.existsByEmailIgnoreCase("sergio@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authController.register(
                new RegisterRequest("Sergio", "sergio@example.com", "+573001112233", "SecurePass1")
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El correo ya se encuentra registrado");
    }

    private Client buildClient(String id, String email, boolean bootstrapAdmin) {
        return Client.builder()
                .id(id)
                .name("Sergio")
                .email(email)
                .password("encoded")
                .phoneNumber("+573000000000")
                .role(Role.ADMIN)
                .active(true)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
