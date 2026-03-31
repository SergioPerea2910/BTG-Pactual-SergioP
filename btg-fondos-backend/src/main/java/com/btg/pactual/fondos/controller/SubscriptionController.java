package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.subscription.SubscriptionRequest;
import com.btg.pactual.fondos.dto.transaction.TransactionResponse;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Suscripciones", description = "Apertura, cancelacion e historial de fondos.")
@SecurityRequirement(name = "bearerAuth")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    @Operation(summary = "Abrir fondo", description = "Registra una nueva vinculacion a un fondo.")
    public ResponseEntity<TransactionResponse> subscribe(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @Valid @RequestBody SubscriptionRequest request) {
        Transaction transaction = subscriptionService.subscribe(
                currentUser.getClient().getId(),
                request.fundId(),
                request.notificationPreference());
        return ResponseEntity.ok(TransactionResponse.from(transaction));
    }

    @DeleteMapping("/{fundId}")
    @Operation(summary = "Cancelar fondo", description = "Cancela una vinculacion activa y devuelve el saldo al cliente.")
    public ResponseEntity<TransactionResponse> cancel(
            @AuthenticationPrincipal ClientUserDetails currentUser,
            @PathVariable String fundId) {
        Transaction transaction = subscriptionService.cancel(currentUser.getClient().getId(), fundId);
        return ResponseEntity.ok(TransactionResponse.from(transaction));
    }

    @GetMapping("/history")
    @Operation(summary = "Consultar historial", description = "Lista las transacciones del cliente autenticado.")
    public List<TransactionResponse> getHistory(@AuthenticationPrincipal ClientUserDetails currentUser) {
        return subscriptionService.getHistory(currentUser.getClient().getId())
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }
}
