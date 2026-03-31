package com.btg.pactual.fondos.service;

import com.btg.pactual.fondos.dto.fund.FundUpsertRequest;
import com.btg.pactual.fondos.exception.BusinessException;
import com.btg.pactual.fondos.exception.ResourceNotFoundException;
import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.repository.ClientRepository;
import com.btg.pactual.fondos.repository.FundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FundCatalogService {

    private final FundRepository fundRepository;
    private final ClientRepository clientRepository;

    public void ensureCatalogAdministrationAccess(Client currentUser) {
        if (currentUser == null || currentUser.getRole() == null) {
            throw new BusinessException("El usuario actual no tiene permisos para administrar fondos");
        }

        if (currentUser.getRole() == Role.ADMIN && Boolean.TRUE.equals(currentUser.getBootstrapAdmin())) {
            throw new BusinessException("Primero debes crear el administrador definitivo para continuar");
        }

        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.FUND_MANAGER) {
            throw new BusinessException("El usuario actual no tiene permisos para administrar fondos");
        }
    }

    @Transactional
    public Fund create(FundUpsertRequest request) {
        Fund fund = Fund.builder()
                .id(UUID.randomUUID().toString())
                .name(normalizeName(request.name()))
                .minimumAmount(request.minimumAmount())
                .category(normalizeCategory(request.category()))
                .build();
        return fundRepository.save(fund);
    }

    @Transactional
    public Fund update(String fundId, FundUpsertRequest request) {
        Fund fund = findFund(fundId);
        fund.setName(normalizeName(request.name()));
        fund.setMinimumAmount(request.minimumAmount());
        fund.setCategory(normalizeCategory(request.category()));
        return fundRepository.save(fund);
    }

    @Transactional
    public void delete(String fundId) {
        Fund fund = findFund(fundId);
        if (clientRepository.existsByActiveSubscriptionsContains(fundId)) {
            throw new BusinessException("No es posible eliminar un fondo con clientes vinculados");
        }

        fundRepository.delete(fund);
    }

    private Fund findFund(String fundId) {
        return fundRepository.findById(fundId)
                .orElseThrow(() -> new ResourceNotFoundException("Fondo no encontrado"));
    }

    private String normalizeName(String value) {
        return value.trim().toUpperCase(Locale.ROOT).replace(" ", "_");
    }

    private String normalizeCategory(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
