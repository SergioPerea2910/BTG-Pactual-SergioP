package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.dto.admin.AdminUserCreateRequest;
import com.btg.pactual.fondos.dto.admin.BootstrapAdminSetupRequest;
import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminManagementServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminManagementService adminManagementService;

    @Test
    void shouldReturnClientsForOperationalAdmin() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN, false, true);
        List<Client> clients = List.of(
                currentAdmin,
                buildClient("user-1", "user@btg.com", Role.USER, false, true)
        );

        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(currentAdmin));
        when(clientRepository.findAll()).thenReturn(clients);

        assertThat(adminManagementService.getClients("admin-1")).containsExactlyElementsOf(clients);
    }

    @Test
    void shouldReturnTransactionsForClientWhenAdminIsOperational() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN, false, true);
        Client targetClient = buildClient("client-1", "client@btg.com", Role.USER, false, true);
        List<Transaction> transactions = List.of(Transaction.builder().id("tx-1").clientId("client-1").build());

        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(currentAdmin));
        when(clientRepository.findById("client-1")).thenReturn(Optional.of(targetClient));
        when(transactionRepository.findByClientIdOrderByTimestampDesc("client-1")).thenReturn(transactions);

        assertThat(adminManagementService.getClientTransactions("admin-1", "client-1"))
                .containsExactlyElementsOf(transactions);
    }

    @Test
    void shouldRejectCreatingInternalUserWithUserRole() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN, false, true);
        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(currentAdmin));

        AdminUserCreateRequest request = new AdminUserCreateRequest(
                "Usuario Final",
                "final@btg.com",
                "+573001112233",
                "SecurePass1",
                Role.USER
        );

        assertThatThrownBy(() -> adminManagementService.createInternalUser("admin-1", request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Solo se pueden crear usuarios internos con rol ADMIN o FUND_MANAGER");
    }

    @Test
    void shouldCreateFundManagerUser() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN, false, true);
        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(currentAdmin));
        when(clientRepository.existsByEmailIgnoreCase("gestor@btg.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass1")).thenReturn("encoded-pass");
        when(clientRepository.save(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Client created = adminManagementService.createInternalUser(
                "admin-1",
                new AdminUserCreateRequest(
                        "Gestor Catalogo",
                        " GESTOR@btg.com ",
                        "+573001112233",
                        "SecurePass1",
                        Role.FUND_MANAGER
                )
        );

        assertThat(created.getEmail()).isEqualTo("gestor@btg.com");
        assertThat(created.getRole()).isEqualTo(Role.FUND_MANAGER);
        assertThat(created.getBootstrapAdmin()).isFalse();
        assertThat(created.getBalance()).isEqualTo(500000.0);
    }

    @Test
    void shouldRejectBootstrapReplacementWithSameEmail() {
        Client bootstrapAdmin = buildClient("admin-1", "bootstrap@btg.com", Role.ADMIN, true, true);
        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(bootstrapAdmin));

        BootstrapAdminSetupRequest request = new BootstrapAdminSetupRequest(
                "Admin Final",
                " bootstrap@btg.com ",
                "+573001112233",
                "SecurePass1"
        );

        assertThatThrownBy(() -> adminManagementService.completeBootstrapAdminSetup("admin-1", request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El nuevo administrador debe usar un correo diferente al admin temporal");
    }

    @Test
    void shouldCreateDefinitiveAdminAndDeactivateBootstrapUser() {
        Client bootstrapAdmin = buildClient("admin-1", "bootstrap@btg.com", Role.ADMIN, true, true);

        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(bootstrapAdmin));
        when(clientRepository.existsByEmailIgnoreCase("nuevo.admin@btg.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass1")).thenReturn("encoded-pass");
        when(clientRepository.save(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Client createdAdmin = adminManagementService.completeBootstrapAdminSetup(
                "admin-1",
                new BootstrapAdminSetupRequest(
                        "Admin Operativo",
                        " nuevo.admin@btg.com ",
                        "+573001112233",
                        "SecurePass1"
                )
        );

        assertThat(createdAdmin.getEmail()).isEqualTo("nuevo.admin@btg.com");
        assertThat(createdAdmin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(createdAdmin.getBootstrapAdmin()).isFalse();

        ArgumentCaptor<Client> saveCaptor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository, times(2)).save(saveCaptor.capture());
        List<Client> savedClients = saveCaptor.getAllValues();
        assertThat(savedClients.get(1).getActive()).isFalse();
        assertThat(savedClients.get(1).getBootstrapAdmin()).isFalse();
    }

    @Test
    void shouldRejectOperationalAdminValidationForBootstrapUser() {
        Client bootstrapAdmin = buildClient("admin-1", "bootstrap@btg.com", Role.ADMIN, true, true);
        when(clientRepository.findById("admin-1")).thenReturn(Optional.of(bootstrapAdmin));

        assertThatThrownBy(() -> adminManagementService.ensureOperationalAdmin("admin-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Primero debes crear el administrador definitivo para continuar");
    }

    @Test
    void shouldRejectOperationalAdminValidationForNonAdmin() {
        Client regularUser = buildClient("user-1", "user@btg.com", Role.USER, false, true);
        when(clientRepository.findById("user-1")).thenReturn(Optional.of(regularUser));

        assertThatThrownBy(() -> adminManagementService.ensureOperationalAdmin("user-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El usuario actual no tiene permisos administrativos");
    }

    private Client buildClient(String id, String email, Role role, boolean bootstrapAdmin, boolean active) {
        return Client.builder()
                .id(id)
                .name("Usuario")
                .email(email)
                .phoneNumber("+573000000000")
                .password("encoded")
                .role(role)
                .balance(500000.0)
                .active(active)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
