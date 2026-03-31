package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.exception.ResourceNotFoundException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
import com.btg.pactual.fondos.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final ClientRepository clientRepository;
    private final FundRepository fundRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;

    @Transactional
    public Transaction subscribe(String clientId, String fundId, NotificationPreference notificationPreference) {
        Client client = findClient(clientId);
        Fund fund = findFund(fundId);
        ensureSubscriptions(client);

        if (client.getBalance() < fund.getMinimumAmount()) {
            throw new BusinessException("No tiene saldo disponible para vincularse al fondo " + fund.getName());
        }

        if (client.getActiveSubscriptions().contains(fundId)) {
            throw new BusinessException("Ya se encuentra vinculado al fondo " + fund.getName());
        }

        client.setBalance(client.getBalance() - fund.getMinimumAmount());
        client.getActiveSubscriptions().add(fund.getId());
        clientRepository.save(client);

        Transaction transaction = Transaction.builder()
                .id(UUID.randomUUID().toString())
                .clientId(clientId)
                .fundId(fundId)
                .fundName(fund.getName())
                .amount(fund.getMinimumAmount())
                .type(TransactionType.OPEN)
                .notificationPreference(notificationPreference)
                .timestamp(LocalDateTime.now())
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        notificationService.sendSubscriptionNotification(client, fund, notificationPreference, savedTransaction);
        return savedTransaction;
    }

    @Transactional
    public Transaction cancel(String clientId, String fundId) {
        Client client = findClient(clientId);
        Fund fund = findFund(fundId);
        ensureSubscriptions(client);

        if (!client.getActiveSubscriptions().contains(fundId)) {
            throw new BusinessException("No esta suscrito a este fondo");
        }

        client.setBalance(client.getBalance() + fund.getMinimumAmount());
        client.getActiveSubscriptions().remove(fundId);
        clientRepository.save(client);

        Transaction transaction = Transaction.builder()
                .id(UUID.randomUUID().toString())
                .clientId(clientId)
                .fundId(fundId)
                .fundName(fund.getName())
                .amount(fund.getMinimumAmount())
                .type(TransactionType.CANCEL)
                .notificationPreference(null)
                .timestamp(LocalDateTime.now())
                .build();

        return transactionRepository.save(transaction);
    }

    public List<Transaction> getHistory(String clientId) {
        findClient(clientId);
        return transactionRepository.findByClientIdOrderByTimestampDesc(clientId);
    }

    private Client findClient(String clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
    }

    private Fund findFund(String fundId) {
        return fundRepository.findById(fundId)
                .orElseThrow(() -> new ResourceNotFoundException("Fondo no encontrado"));
    }

    private void ensureSubscriptions(Client client) {
        if (client.getActiveSubscriptions() == null) {
            client.setActiveSubscriptions(new ArrayList<>());
        }
    }
}
