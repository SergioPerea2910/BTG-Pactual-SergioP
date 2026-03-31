package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.security.ClientUserDetails;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class ClientControllerTest {

    private final ClientController clientController = new ClientController();

    @Test
    void shouldReturnCurrentClientProfile() {
        Client client = Client.builder()
                .id("client-1")
                .name("Sergio Perea")
                .email("sergio@example.com")
                .phoneNumber("+573001112233")
                .balance(500000.0)
                .role(Role.USER)
                .active(true)
                .bootstrapAdmin(false)
                .activeSubscriptions(new ArrayList<>())
                .build();

        var response = clientController.getClient(new ClientUserDetails(client));

        assertThat(response.email()).isEqualTo("sergio@example.com");
        assertThat(response.balance()).isEqualTo(500000.0);
        assertThat(response.activeSubscriptions()).isEmpty();
    }
}
