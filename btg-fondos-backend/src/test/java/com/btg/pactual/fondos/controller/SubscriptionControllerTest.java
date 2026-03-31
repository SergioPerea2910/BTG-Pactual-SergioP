package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.subscription.SubscriptionRequest;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.SubscriptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionControllerTest {

    @Mock
    private SubscriptionService subscriptionService;

    @InjectMocks
    private SubscriptionController subscriptionController;

    @Test
    void shouldSubscribeClient() {
        Client currentClient = buildClient();
        Transaction transaction = buildTransaction(TransactionType.OPEN);
        SubscriptionRequest request = new SubscriptionRequest("1", NotificationPreference.EMAIL);
        when(subscriptionService.subscribe("client-1", "1", NotificationPreference.EMAIL)).thenReturn(transaction);

        ResponseEntity<?> response = subscriptionController.subscribe(new ClientUserDetails(currentClient), request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        verify(subscriptionService).subscribe("client-1", "1", NotificationPreference.EMAIL);
    }

    @Test
    void shouldCancelSubscription() {
        Client currentClient = buildClient();
        Transaction transaction = buildTransaction(TransactionType.CANCEL);
        when(subscriptionService.cancel("client-1", "1")).thenReturn(transaction);

        ResponseEntity<?> response = subscriptionController.cancel(new ClientUserDetails(currentClient), "1");

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        verify(subscriptionService).cancel("client-1", "1");
    }

    @Test
    void shouldReturnHistory() {
        Client currentClient = buildClient();
        List<Transaction> history = List.of(buildTransaction(TransactionType.OPEN));
        when(subscriptionService.getHistory("client-1")).thenReturn(history);

        var response = subscriptionController.getHistory(new ClientUserDetails(currentClient));

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().type()).isEqualTo(TransactionType.OPEN);
    }

    private Client buildClient() {
        return Client.builder()
                .id("client-1")
                .name("Sergio")
                .email("sergio@example.com")
                .password("encoded")
                .role(Role.USER)
                .active(true)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }

    private Transaction buildTransaction(TransactionType type) {
        return Transaction.builder()
                .id("tx-1")
                .clientId("client-1")
                .fundId("1")
                .fundName("FPV_BTG_PACTUAL_RECAUDADORA")
                .amount(75000.0)
                .type(type)
                .notificationPreference(NotificationPreference.EMAIL)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
