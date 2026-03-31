package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.dto.fund.FundUpsertRequest;
import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.exception.ResourceNotFoundException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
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
class FundCatalogServiceTest {

    @Mock
    private FundRepository fundRepository;

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private FundCatalogService fundCatalogService;

    @Test
    void shouldRejectBootstrapAdminWhenManagingCatalog() {
        Client bootstrapAdmin = buildClient(Role.ADMIN, true);

        assertThatThrownBy(() -> fundCatalogService.ensureCatalogAdministrationAccess(bootstrapAdmin))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Primero debes crear el administrador definitivo para continuar");
    }

    @Test
    void shouldRejectUserRoleWhenManagingCatalog() {
        Client user = buildClient(Role.USER, false);

        assertThatThrownBy(() -> fundCatalogService.ensureCatalogAdministrationAccess(user))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El usuario actual no tiene permisos para administrar fondos");
    }

    @Test
    void shouldCreateFundNormalizingNameAndCategory() {
        FundUpsertRequest request = new FundUpsertRequest(" Fondo dinamica premium ", 150000.0, " fpv ");
        when(fundRepository.save(any(Fund.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Fund created = fundCatalogService.create(request);

        assertThat(created.getName()).isEqualTo("FONDO_DINAMICA_PREMIUM");
        assertThat(created.getCategory()).isEqualTo("FPV");
        assertThat(created.getMinimumAmount()).isEqualTo(150000.0);
    }

    @Test
    void shouldUpdateExistingFund() {
        Fund fund = Fund.builder().id("fund-1").name("OLD").minimumAmount(50000.0).category("FIC").build();
        when(fundRepository.findById("fund-1")).thenReturn(Optional.of(fund));
        when(fundRepository.save(fund)).thenReturn(fund);

        Fund updated = fundCatalogService.update("fund-1", new FundUpsertRequest(" nuevo nombre ", 99000.0, " fpv "));

        assertThat(updated.getName()).isEqualTo("NUEVO_NOMBRE");
        assertThat(updated.getCategory()).isEqualTo("FPV");
        assertThat(updated.getMinimumAmount()).isEqualTo(99000.0);
    }

    @Test
    void shouldFailWhenUpdatingUnknownFund() {
        when(fundRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fundCatalogService.update("missing", new FundUpsertRequest("X", 1.0, "FIC")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Fondo no encontrado");
    }

    @Test
    void shouldNotDeleteFundWithLinkedClients() {
        Fund fund = Fund.builder().id("fund-1").build();
        when(fundRepository.findById("fund-1")).thenReturn(Optional.of(fund));
        when(clientRepository.existsByActiveSubscriptionsContains("fund-1")).thenReturn(true);

        assertThatThrownBy(() -> fundCatalogService.delete("fund-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("No es posible eliminar un fondo con clientes vinculados");

        verify(fundRepository, never()).delete(any(Fund.class));
    }

    @Test
    void shouldDeleteFundWithoutLinkedClients() {
        Fund fund = Fund.builder().id("fund-1").build();
        when(fundRepository.findById("fund-1")).thenReturn(Optional.of(fund));
        when(clientRepository.existsByActiveSubscriptionsContains("fund-1")).thenReturn(false);

        fundCatalogService.delete("fund-1");

        verify(fundRepository).delete(fund);
    }

    private Client buildClient(Role role, boolean bootstrapAdmin) {
        return Client.builder()
                .id("client-1")
                .name("Admin")
                .email("admin@example.com")
                .password("encoded")
                .role(role)
                .active(true)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
