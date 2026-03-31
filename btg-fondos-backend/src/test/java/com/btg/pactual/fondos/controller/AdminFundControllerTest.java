package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.dto.fund.FundUpsertRequest;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.FundRepository;
import com.btg.pactual.fondos.security.ClientUserDetails;
import com.btg.pactual.fondos.service.FundCatalogService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminFundControllerTest {

    @Mock
    private FundRepository fundRepository;

    @Mock
    private FundCatalogService fundCatalogService;

    @InjectMocks
    private AdminFundController adminFundController;

    @Test
    void shouldReturnFundsForCatalogAdmin() {
        Client currentUser = buildClient();
        List<Fund> funds = List.of(Fund.builder().id("1").name("FUND").build());
        when(fundRepository.findAll()).thenReturn(funds);

        List<Fund> response = adminFundController.getFunds(new ClientUserDetails(currentUser));

        verify(fundCatalogService).ensureCatalogAdministrationAccess(currentUser);
        assertThat(response).containsExactlyElementsOf(funds);
    }

    @Test
    void shouldCreateFund() {
        Client currentUser = buildClient();
        FundUpsertRequest request = new FundUpsertRequest("Fondo", 100000.0, "FPV");
        Fund created = Fund.builder().id("fund-1").name("FONDO").build();
        when(fundCatalogService.create(request)).thenReturn(created);

        Fund response = adminFundController.createFund(new ClientUserDetails(currentUser), request);

        verify(fundCatalogService).ensureCatalogAdministrationAccess(currentUser);
        assertThat(response.getId()).isEqualTo("fund-1");
    }

    @Test
    void shouldUpdateFund() {
        Client currentUser = buildClient();
        FundUpsertRequest request = new FundUpsertRequest("Fondo", 100000.0, "FPV");
        Fund updated = Fund.builder().id("fund-1").name("FONDO").build();
        when(fundCatalogService.update("fund-1", request)).thenReturn(updated);

        Fund response = adminFundController.updateFund(new ClientUserDetails(currentUser), "fund-1", request);

        verify(fundCatalogService).ensureCatalogAdministrationAccess(currentUser);
        assertThat(response.getName()).isEqualTo("FONDO");
    }

    @Test
    void shouldDeleteFund() {
        Client currentUser = buildClient();

        adminFundController.deleteFund(new ClientUserDetails(currentUser), "fund-1");

        verify(fundCatalogService).ensureCatalogAdministrationAccess(currentUser);
        verify(fundCatalogService).delete("fund-1");
    }

    private Client buildClient() {
        return Client.builder()
                .id("admin-1")
                .name("Admin")
                .email("admin@btg.com")
                .password("encoded")
                .role(Role.ADMIN)
                .active(true)
                .bootstrapAdmin(false)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
