package com.btg.pactual.fondos.config;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final FundRepository fundRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.email:}")
    private String adminEmail;

    @Value("${app.seed.admin.password:}")
    private String adminPassword;

    @Value("${app.seed.admin.name:Administrador BTG}")
    private String adminName;

    @Value("${app.seed.admin.phone-number:+570000000000}")
    private String adminPhoneNumber;

    @Override
    public void run(String... args) {
        if (fundRepository.count() == 0) {
            log.info("Inicializando catalogo de fondos...");
            fundRepository.saveAll(List.of(
                    Fund.builder().id("1").name("FPV_BTG_PACTUAL_RECAUDADORA").minimumAmount(75000.0).category("FPV").build(),
                    Fund.builder().id("2").name("FPV_BTG_PACTUAL_ECOPETROL").minimumAmount(125000.0).category("FPV").build(),
                    Fund.builder().id("3").name("DEUDAPRIVADA").minimumAmount(50000.0).category("FIC").build(),
                    Fund.builder().id("4").name("FDO-ACCIONES").minimumAmount(250000.0).category("FIC").build(),
                    Fund.builder().id("5").name("FPV_BTG_PACTUAL_DINAMICA").minimumAmount(100000.0).category("FPV").build()
            ));
        }

        seedOrUpdateClient("sergio@example.com", "Sergio Perea", "+573000000000", "password123", Role.USER, false);

        if (StringUtils.hasText(adminEmail) && StringUtils.hasText(adminPassword)) {
            if (hasDifferentOperationalAdmin(adminEmail)) {
                log.info("Ya existe un administrador definitivo activo. Se omite la creacion del admin bootstrap.");
                return;
            }

            seedOrUpdateBootstrapAdmin(adminEmail, adminName, adminPhoneNumber, adminPassword);
        }
    }

    private boolean hasDifferentOperationalAdmin(String bootstrapEmail) {
        String normalizedBootstrapEmail = normalizeEmail(bootstrapEmail);
        return clientRepository.findByRole(Role.ADMIN)
                .stream()
                .filter(client -> Boolean.TRUE.equals(client.getActive()))
                .anyMatch(client -> !Boolean.TRUE.equals(client.getBootstrapAdmin())
                        && !normalizedBootstrapEmail.equals(normalizeEmail(client.getEmail())));
    }

    private void seedOrUpdateBootstrapAdmin(
            String email,
            String name,
            String phoneNumber,
            String rawPassword) {
        String normalizedEmail = normalizeEmail(email);
        Client existingClient = clientRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (existingClient != null) {
            boolean updated = false;

            if (existingClient.getRole() != Role.ADMIN) {
                existingClient.setRole(Role.ADMIN);
                updated = true;
            }

            if (!Boolean.TRUE.equals(existingClient.getActive())) {
                existingClient.setActive(true);
                updated = true;
            }

            if (!Boolean.TRUE.equals(existingClient.getBootstrapAdmin())) {
                existingClient.setBootstrapAdmin(true);
                updated = true;
            }

            if (!passwordEncoder.matches(rawPassword, existingClient.getPassword())) {
                existingClient.setPassword(passwordEncoder.encode(rawPassword));
                updated = true;
            }

            if (updated) {
                clientRepository.save(existingClient);
            }
            return;
        }

        seedOrUpdateClient(email, name, phoneNumber, rawPassword, Role.ADMIN, true);
    }

    private void seedOrUpdateClient(
            String email,
            String name,
            String phoneNumber,
            String rawPassword,
            Role role,
            boolean bootstrapAdmin) {
        String normalizedEmail = normalizeEmail(email);
        Client existingClient = clientRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (existingClient != null) {
            boolean updated = false;

            if (existingClient.getActive() == null) {
                existingClient.setActive(true);
                updated = true;
            }

            if (existingClient.getBootstrapAdmin() == null) {
                existingClient.setBootstrapAdmin(bootstrapAdmin);
                updated = true;
            }

            if (existingClient.getRole() == null) {
                existingClient.setRole(role);
                updated = true;
            }

            if (updated) {
                clientRepository.save(existingClient);
            }
            return;
        }

        log.info("Inicializando usuario base con rol {}", role);
        clientRepository.save(Client.builder()
                .id(UUID.randomUUID().toString())
                .name(name)
                .email(normalizedEmail)
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .phoneNumber(phoneNumber)
                .balance(500000.0)
                .active(true)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
