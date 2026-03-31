package com.btg.pactual.fondos.config;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private FundRepository fundRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DataInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dataInitializer, "adminEmail", "");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "");
        ReflectionTestUtils.setField(dataInitializer, "adminName", "Administrador BTG");
        ReflectionTestUtils.setField(dataInitializer, "adminPhoneNumber", "+570000000000");
    }

    @Test
    void shouldSeedDefaultFundsUsingPdfValues() {
        when(fundRepository.count()).thenReturn(0L);
        when(clientRepository.findByEmailIgnoreCase("sergio@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("encoded-base-user");

        dataInitializer.run();

        ArgumentCaptor<List<Fund>> fundsCaptor = ArgumentCaptor.forClass(List.class);
        verify(fundRepository).saveAll(fundsCaptor.capture());

        assertThat(fundsCaptor.getValue())
                .extracting(Fund::getId, Fund::getName, Fund::getMinimumAmount, Fund::getCategory)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("1", "FPV_BTG_PACTUAL_RECAUDADORA", 75000.0, "FPV"),
                        org.assertj.core.groups.Tuple.tuple("2", "FPV_BTG_PACTUAL_ECOPETROL", 125000.0, "FPV"),
                        org.assertj.core.groups.Tuple.tuple("3", "DEUDAPRIVADA", 50000.0, "FIC"),
                        org.assertj.core.groups.Tuple.tuple("4", "FDO-ACCIONES", 250000.0, "FIC"),
                        org.assertj.core.groups.Tuple.tuple("5", "FPV_BTG_PACTUAL_DINAMICA", 100000.0, "FPV")
                );

        ArgumentCaptor<Client> clientCaptor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(clientCaptor.capture());
        assertThat(clientCaptor.getValue().getEmail()).isEqualTo("sergio@example.com");
        assertThat(clientCaptor.getValue().getBalance()).isEqualTo(500000.0);
        assertThat(clientCaptor.getValue().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void shouldSkipBootstrapAdminWhenAnotherOperationalAdminAlreadyExists() {
        ReflectionTestUtils.setField(dataInitializer, "adminEmail", "bootstrap@btg.local");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "AdminPass1");

        Client baseUser = buildClient("base-user", "sergio@example.com", Role.USER, false, true);
        Client operationalAdmin = buildClient("oper-admin", "admin.real@btg.local", Role.ADMIN, false, true);

        when(fundRepository.count()).thenReturn(2L);
        when(clientRepository.findByEmailIgnoreCase("sergio@example.com")).thenReturn(Optional.of(baseUser));
        when(clientRepository.findByRole(Role.ADMIN)).thenReturn(List.of(operationalAdmin));

        dataInitializer.run();

        verify(clientRepository, never()).findByEmailIgnoreCase("bootstrap@btg.local");
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void shouldUpdateExistingBootstrapAdminWhenItAlreadyExists() {
        ReflectionTestUtils.setField(dataInitializer, "adminEmail", "bootstrap@btg.local");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "AdminPass1");

        Client baseUser = buildClient("base-user", "sergio@example.com", Role.USER, false, true);
        Client bootstrapUser = buildClient("bootstrap-id", "bootstrap@btg.local", Role.USER, false, false);
        bootstrapUser.setPassword("old-hash");

        when(fundRepository.count()).thenReturn(1L);
        when(clientRepository.findByEmailIgnoreCase("sergio@example.com")).thenReturn(Optional.of(baseUser));
        when(clientRepository.findByRole(Role.ADMIN)).thenReturn(List.of());
        when(clientRepository.findByEmailIgnoreCase("bootstrap@btg.local")).thenReturn(Optional.of(bootstrapUser));
        when(passwordEncoder.matches("AdminPass1", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("AdminPass1")).thenReturn("new-hash");

        dataInitializer.run();

        assertThat(bootstrapUser.getRole()).isEqualTo(Role.ADMIN);
        assertThat(bootstrapUser.getBootstrapAdmin()).isTrue();
        assertThat(bootstrapUser.getActive()).isTrue();
        assertThat(bootstrapUser.getPassword()).isEqualTo("new-hash");
        verify(clientRepository).save(bootstrapUser);
    }

    private Client buildClient(String id, String email, Role role, boolean bootstrapAdmin, boolean active) {
        return Client.builder()
                .id(id)
                .name("Usuario")
                .email(email)
                .password("encoded")
                .phoneNumber("+573000000000")
                .balance(500000.0)
                .role(role)
                .active(active)
                .bootstrapAdmin(bootstrapAdmin)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }
}
