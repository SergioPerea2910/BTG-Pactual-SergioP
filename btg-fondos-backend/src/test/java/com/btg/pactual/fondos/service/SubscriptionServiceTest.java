package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
import com.btg.pactual.fondos.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private FundRepository fundRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private SubscriptionService subscriptionService;

    private Client client;
    private Fund fund;

    @BeforeEach
    void setUp() {
        client = Client.builder()
                .id("client-1")
                .name("Sergio")
                .email("sergio@example.com")
                .phoneNumber("+573000000000")
                .balance(500000.0)
                .role(Role.USER)
                .activeSubscriptions(new ArrayList<>())
                .build();

        fund = Fund.builder()
                .id("1")
                .name("FPV_BTG_PACTUAL_RECAUDADORA")
                .minimumAmount(75000.0)
                .category("FPV")
                .build();
    }

    @Test
    void shouldSubscribeClientAndSendNotification() {
        when(clientRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(fundRepository.findById("1")).thenReturn(Optional.of(fund));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction transaction = subscriptionService.subscribe("client-1", "1", NotificationPreference.EMAIL);

        assertThat(transaction.getType()).isEqualTo(TransactionType.OPEN);
        assertThat(transaction.getNotificationPreference()).isEqualTo(NotificationPreference.EMAIL);
        assertThat(client.getBalance()).isEqualTo(425000.0);
        assertThat(client.getActiveSubscriptions()).containsExactly("1");
        verify(notificationService).sendSubscriptionNotification(client, fund, NotificationPreference.EMAIL, transaction);
    }

    @Test
    void shouldRejectSubscriptionWhenBalanceIsInsufficient() {
        client.setBalance(1000.0);
        when(clientRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(fundRepository.findById("1")).thenReturn(Optional.of(fund));

        assertThatThrownBy(() -> subscriptionService.subscribe("client-1", "1", NotificationPreference.SMS))
                .isInstanceOf(BusinessException.class)
                .hasMessage("No tiene saldo disponible para vincularse al fondo FPV_BTG_PACTUAL_RECAUDADORA");

        verify(transactionRepository, never()).save(any(Transaction.class));
        verify(notificationService, never()).sendSubscriptionNotification(any(), any(), any(), any());
    }

    @Test
    void shouldRejectDuplicateSubscription() {
        client.getActiveSubscriptions().add("1");
        when(clientRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(fundRepository.findById("1")).thenReturn(Optional.of(fund));

        assertThatThrownBy(() -> subscriptionService.subscribe("client-1", "1", NotificationPreference.EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ya se encuentra vinculado al fondo FPV_BTG_PACTUAL_RECAUDADORA");

        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void shouldCancelSubscriptionAndRestoreBalance() {
        client.getActiveSubscriptions().add("1");
        client.setBalance(425000.0);

        when(clientRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(fundRepository.findById("1")).thenReturn(Optional.of(fund));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction transaction = subscriptionService.cancel("client-1", "1");

        assertThat(transaction.getType()).isEqualTo(TransactionType.CANCEL);
        assertThat(client.getBalance()).isEqualTo(500000.0);
        assertThat(client.getActiveSubscriptions()).isEmpty();

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(transactionCaptor.capture());
        assertThat(transactionCaptor.getValue().getAmount()).isEqualTo(75000.0);
    }

    @Test
    void shouldRejectCancellationWhenClientIsNotSubscribed() {
        when(clientRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(fundRepository.findById("1")).thenReturn(Optional.of(fund));

        assertThatThrownBy(() -> subscriptionService.cancel("client-1", "1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("No esta suscrito a este fondo");

        verify(transactionRepository, never()).save(any(Transaction.class));
    }
}
