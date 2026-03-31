package com.btg.pactual.fondos.dto.subscription;

import com.btg.pactual.fondos.model.NotificationPreference;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubscriptionRequest(
        @NotBlank String fundId,
        @NotNull NotificationPreference notificationPreference
) {
}
