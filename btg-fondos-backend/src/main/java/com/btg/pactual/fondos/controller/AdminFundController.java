package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.fund.FundUpsertRequest;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.repository.FundRepository;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.FundCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/funds")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FUND_MANAGER')")
@Tag(name = "Catalogo Administrativo", description = "Gestion interna del catalogo de fondos.")
@SecurityRequirement(name = "bearerAuth")
public class AdminFundController {

    private final FundRepository fundRepository;
    private final FundCatalogService fundCatalogService;

    @GetMapping
    @Operation(summary = "Listar fondos administrables", description = "Consulta el catalogo de fondos desde el modulo interno.")
    public List<Fund> getFunds(@AuthenticationPrincipal ClientUserDetails currentUser) {
        fundCatalogService.ensureCatalogAdministrationAccess(currentUser.getClient());
        return fundRepository.findAll();
    }

    @PostMapping
    @Operation(summary = "Crear fondo", description = "Crea un nuevo fondo disponible para el catalogo.")
    public Fund createFund(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @Valid @RequestBody FundUpsertRequest request) {
        fundCatalogService.ensureCatalogAdministrationAccess(currentUser.getClient());
        return fundCatalogService.create(request);
    }

    @PutMapping("/{fundId}")
    @Operation(summary = "Actualizar fondo", description = "Actualiza nombre, categoria y monto minimo de un fondo.")
    public Fund updateFund(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @PathVariable String fundId,
            @Valid @RequestBody FundUpsertRequest request) {
        fundCatalogService.ensureCatalogAdministrationAccess(currentUser.getClient());
        return fundCatalogService.update(fundId, request);
    }

    @DeleteMapping("/{fundId}")
    @Operation(summary = "Eliminar fondo", description = "Elimina un fondo si no tiene clientes vinculados.")
    public void deleteFund(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @PathVariable String fundId) {
        fundCatalogService.ensureCatalogAdministrationAccess(currentUser.getClient());
        fundCatalogService.delete(fundId);
    }
}
