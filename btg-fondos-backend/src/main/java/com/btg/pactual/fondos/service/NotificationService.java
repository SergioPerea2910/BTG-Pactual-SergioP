package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Transaction;

public interface NotificationService {
    void sendSubscriptionNotification(
            Client client,
            Fund fund,
            NotificationPreference notificationPreference,
            Transaction transaction);
}
