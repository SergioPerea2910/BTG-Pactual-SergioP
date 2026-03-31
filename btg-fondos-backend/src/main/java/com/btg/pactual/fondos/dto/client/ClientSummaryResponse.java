package com.btg.pactual.fondos.dto.client;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;

public record ClientSummaryResponse(
        String id,
        String name,
        String email,
        String phoneNumber,
        Double balance,
        Role role,
        boolean active,
        boolean bootstrapAdmin
) {
    public static ClientSummaryResponse from(Client client) {
        return new ClientSummaryResponse(
                client.getId(),
                client.getName(),
                client.getEmail(),
                client.getPhoneNumber(),
                client.getBalance(),
                client.getRole(),
                Boolean.TRUE.equals(client.getActive()),
                Boolean.TRUE.equals(client.getBootstrapAdmin())
        );
    }
}
