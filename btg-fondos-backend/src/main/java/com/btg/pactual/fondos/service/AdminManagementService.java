package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.dto.admin.AdminUserCreateRequest;
import com.btg.pactual.fondos.dto.admin.BootstrapAdminSetupRequest;
import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.exception.ResourceNotFoundException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminManagementService {

    private final ClientRepository clientRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    public List<Client> getClients(String currentAdminId) {
        ensureOperationalAdmin(currentAdminId);
        return clientRepository.findAll();
    }

    public List<Transaction> getClientTransactions(String currentAdminId, String clientId) {
        ensureOperationalAdmin(currentAdminId);
        findClient(clientId);
        return transactionRepository.findByClientIdOrderByTimestampDesc(clientId);
    }

    @Transactional
    public Client createInternalUser(String currentAdminId, AdminUserCreateRequest request) {
        ensureOperationalAdmin(currentAdminId);
        if (request.role() != Role.ADMIN && request.role() != Role.FUND_MANAGER) {
            throw new BusinessException("Solo se pueden crear usuarios internos con rol ADMIN o FUND_MANAGER");
        }

        return saveClient(
                request.name(),
                request.email(),
                request.phoneNumber(),
                request.password(),
                request.role(),
                false
        );
    }

    @Transactional
    public Client completeBootstrapAdminSetup(String currentAdminId, BootstrapAdminSetupRequest request) {
        Client currentAdmin = findClient(currentAdminId);
        if (!Boolean.TRUE.equals(currentAdmin.getBootstrapAdmin())) {
            throw new BusinessException("El usuario actual no requiere configuracion bootstrap");
        }

        String normalizedCurrentEmail = normalizeEmail(currentAdmin.getEmail());
        String normalizedNewEmail = normalizeEmail(request.email());
        if (normalizedCurrentEmail.equals(normalizedNewEmail)) {
            throw new BusinessException("El nuevo administrador debe usar un correo diferente al admin temporal");
        }

        Client newAdmin = saveClient(
                request.name(),
                request.email(),
                request.phoneNumber(),
                request.password(),
                Role.ADMIN,
                false
        );

        currentAdmin.setActive(false);
        currentAdmin.setBootstrapAdmin(false);
        clientRepository.save(currentAdmin);
        return newAdmin;
    }

    public void ensureOperationalAdmin(String currentAdminId) {
        Client currentAdmin = findClient(currentAdminId);
        if (currentAdmin.getRole() != Role.ADMIN) {
            throw new BusinessException("El usuario actual no tiene permisos administrativos");
        }

        if (Boolean.TRUE.equals(currentAdmin.getBootstrapAdmin())) {
            throw new BusinessException("Primero debes crear el administrador definitivo para continuar");
        }
    }

    private Client saveClient(
            String name,
            String email,
            String phoneNumber,
            String rawPassword,
            Role role,
            boolean bootstrapAdmin) {
        String normalizedEmail = normalizeEmail(email);
        if (clientRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("El correo ya se encuentra registrado");
        }

        Client client = Client.builder()
                .id(UUID.randomUUID().toString())
                .name(name.trim())
                .email(normalizedEmail)
                .phoneNumber(phoneNumber.trim())
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .balance(500000.0)
                .active(true)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build();

        return clientRepository.save(client);
    }

    private Client findClient(String clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
    }

    private String normalizeEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return email;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
