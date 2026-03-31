package com.btg.pactual.fondos.dto.client;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;

import java.util.List;

public record ClientResponse(
        String id,
        String name,
        String email,
        String phoneNumber,
        Double balance,
        Role role,
        boolean active,
        boolean bootstrapAdmin,
        List<String> activeSubscriptions
) {
    public static ClientResponse from(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getName(),
                client.getEmail(),
                client.getPhoneNumber(),
                client.getBalance(),
                client.getRole(),
                Boolean.TRUE.equals(client.getActive()),
                Boolean.TRUE.equals(client.getBootstrapAdmin()),
                List.copyOf(client.getActiveSubscriptions())
        );
    }
}
