package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.client.ClientResponse;
import com.btg.pactual.fondos.security.ClientUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients")
@Tag(name = "Clientes", description = "Informacion del cliente autenticado.")
@SecurityRequirement(name = "bearerAuth")
public class ClientController {

    @GetMapping("/me")
    @Operation(summary = "Consultar perfil", description = "Devuelve los datos del cliente autenticado.")
    public ClientResponse getClient(@AuthenticationPrincipal ClientUserDetails currentUser) {
        return ClientResponse.from(currentUser.getClient());
    }
}
