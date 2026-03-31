package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.admin.AdminUserCreateRequest;
import com.btg.pactual.fondos.dto.admin.BootstrapAdminSetupRequest;
import com.btg.pactual.fondos.dto.common.MessageResponse;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.AdminManagementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminManagementService adminManagementService;

    @InjectMocks
    private AdminController adminController;

    @Test
    void shouldReturnMappedClients() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN);
        Client managedClient = buildClient("client-1", "client@btg.com", Role.USER);
        when(adminManagementService.getClients("admin-1")).thenReturn(List.of(managedClient));

        var response = adminController.getClients(new ClientUserDetails(currentAdmin));

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().email()).isEqualTo("client@btg.com");
    }

    @Test
    void shouldReturnMappedTransactions() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN);
        Transaction transaction = Transaction.builder()
                .id("tx-1")
                .clientId("client-1")
                .fundId("1")
                .fundName("FPV_BTG_PACTUAL_RECAUDADORA")
                .amount(75000.0)
                .type(TransactionType.OPEN)
                .timestamp(LocalDateTime.now())
                .build();
        when(adminManagementService.getClientTransactions("admin-1", "client-1")).thenReturn(List.of(transaction));

        var response = adminController.getClientTransactions(new ClientUserDetails(currentAdmin), "client-1");

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().id()).isEqualTo("tx-1");
    }

    @Test
    void shouldCreateInternalUser() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN);
        Client createdUser = buildClient("user-1", "gestor@btg.com", Role.FUND_MANAGER);
        AdminUserCreateRequest request = new AdminUserCreateRequest(
                "Gestor",
                "gestor@btg.com",
                "+573001112233",
                "SecurePass1",
                Role.FUND_MANAGER
        );
        when(adminManagementService.createInternalUser("admin-1", request)).thenReturn(createdUser);

        var response = adminController.createInternalUser(new ClientUserDetails(currentAdmin), request);

        assertThat(response.email()).isEqualTo("gestor@btg.com");
        assertThat(response.role()).isEqualTo(Role.FUND_MANAGER);
    }

    @Test
    void shouldCompleteBootstrapSetup() {
        Client currentAdmin = buildClient("admin-1", "admin@btg.com", Role.ADMIN);
        BootstrapAdminSetupRequest request = new BootstrapAdminSetupRequest(
                "Admin Final",
                "final@btg.com",
                "+573001112233",
                "SecurePass1"
        );

        MessageResponse response = adminController.completeBootstrapSetup(new ClientUserDetails(currentAdmin), request);

        verify(adminManagementService).completeBootstrapAdminSetup("admin-1", request);
        assertThat(response.message()).isEqualTo("Administrador definitivo creado y admin temporal desactivado");
    }

    private Client buildClient(String id, String email, Role role) {
        return Client.builder()
                .id(id)
                .name("Usuario")
                .email(email)
                .password("encoded")
                .phoneNumber("+573000000000")
                .role(role)
                .balance(500000.0)
                .active(true)
                .bootstrapAdmin(false)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
