package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.repository.FundRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/funds")
@RequiredArgsConstructor
@Tag(name = "Fondos", description = "Consulta del catalogo de fondos disponibles.")
@SecurityRequirement(name = "bearerAuth")
public class FundController {

    private final FundRepository fundRepository;

    @GetMapping
    @Operation(summary = "Listar fondos", description = "Obtiene el catalogo completo de fondos habilitados.")
    public List<Fund> getAllFunds() {
        return fundRepository.findAll();
    }
}
