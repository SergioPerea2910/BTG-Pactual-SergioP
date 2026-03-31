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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticacion", description = "Registro e inicio de sesion de usuarios.")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion", description = "Genera un JWT para el usuario autenticado.")
    @SecurityRequirements
    public AuthResponse login(@Valid @RequestBody LoginRequest loginRequest) {
        String normalizedEmail = normalizeEmail(loginRequest.email());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, loginRequest.password()));

        Client client = clientRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BusinessException("No fue posible autenticar al usuario"));

        String token = jwtUtil.generateToken(client);
        return new AuthResponse(
                token,
                client.getId(),
                client.getName(),
                client.getEmail(),
                client.getRole(),
                Boolean.TRUE.equals(client.getBootstrapAdmin())
        );
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar usuario", description = "Crea una nueva cuenta de cliente con saldo inicial.")
    @SecurityRequirements
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (clientRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("El correo ya se encuentra registrado");
        }

        Client newClient = Client.builder()
                .id(UUID.randomUUID().toString())
                .name(request.name().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .phoneNumber(request.phoneNumber().trim())
                .balance(500000.0)
                .role(Role.USER)
                .active(true)
                .bootstrapAdmin(false)
                .activeSubscriptions(new ArrayList<>())
                .build();

        clientRepository.save(newClient);
        return new MessageResponse("Usuario registrado exitosamente");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
