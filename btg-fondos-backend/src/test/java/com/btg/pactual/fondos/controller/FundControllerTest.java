package com.btg.pactual.fondos.controller;

import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.repository.FundRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FundControllerTest {

    @Mock
    private FundRepository fundRepository;

    @InjectMocks
    private FundController fundController;

    @Test
    void shouldReturnAllFunds() {
        List<Fund> funds = List.of(
                Fund.builder().id("1").name("FPV_BTG_PACTUAL_RECAUDADORA").build(),
                Fund.builder().id("2").name("FPV_BTG_PACTUAL_ECOPETROL").build()
        );
        when(fundRepository.findAll()).thenReturn(funds);

        assertThat(fundController.getAllFunds()).containsExactlyElementsOf(funds);
    }
}
