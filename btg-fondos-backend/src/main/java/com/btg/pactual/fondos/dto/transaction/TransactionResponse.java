package com.btg.pactual.fondos.dto.transaction;

import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;

import java.time.LocalDateTime;

public record TransactionResponse(
        String id,
        String clientId,
        String fundId,
        String fundName,
        Double amount,
        TransactionType type,
        NotificationPreference notificationPreference,
        LocalDateTime timestamp
) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getClientId(),
                transaction.getFundId(),
                transaction.getFundName(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getNotificationPreference(),
                transaction.getTimestamp()
        );
    }
}
