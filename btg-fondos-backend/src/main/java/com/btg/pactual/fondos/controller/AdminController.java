package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.admin.AdminUserCreateRequest;
import com.btg.pactual.fondos.dto.admin.BootstrapAdminSetupRequest;
import com.btg.pactual.fondos.dto.client.ClientSummaryResponse;
import com.btg.pactual.fondos.dto.common.MessageResponse;
import com.btg.pactual.fondos.dto.transaction.TransactionResponse;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.AdminManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Administracion", description = "Gestion de clientes y usuarios internos.")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AdminManagementService adminManagementService;

    @GetMapping("/clients")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar clientes", description = "Consulta todas las cuentas registradas en la plataforma.")
    public List<ClientSummaryResponse> getClients(@AuthenticationPrincipal ClientUserDetails currentUser) {
        return adminManagementService.getClients(currentUser.getClient().getId())
                .stream()
                .map(ClientSummaryResponse::from)
                .toList();
    }

    @GetMapping("/transactions/{clientId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar movimientos de un cliente", description = "Lista las transacciones asociadas a un cliente especifico.")
    public List<TransactionResponse> getClientTransactions(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @PathVariable String clientId) {
        return adminManagementService.getClientTransactions(currentUser.getClient().getId(), clientId)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear usuario interno", description = "Crea un usuario con rol ADMIN o FUND_MANAGER.")
    public ClientSummaryResponse createInternalUser(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @Valid @RequestBody AdminUserCreateRequest request) {
        return ClientSummaryResponse.from(adminManagementService.createInternalUser(currentUser.getClient().getId(), request));
    }

    @PostMapping("/bootstrap/setup")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear administrador definitivo", description = "Reemplaza el administrador bootstrap por un administrador operativo.")
    public MessageResponse completeBootstrapSetup(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @Valid @RequestBody BootstrapAdminSetupRequest request) {
        adminManagementService.completeBootstrapAdminSetup(currentUser.getClient().getId(), request);
        return new MessageResponse("Administrador definitivo creado y admin temporal desactivado");
    }
}
