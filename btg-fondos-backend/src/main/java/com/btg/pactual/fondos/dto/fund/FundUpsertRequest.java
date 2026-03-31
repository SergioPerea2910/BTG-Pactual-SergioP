package com.btg.pactual.fondos.dto.fund;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FundUpsertRequest(
        @NotBlank @Size(max = 160) String name,
        @NotNull @DecimalMin(value = "1.0", inclusive = true) Double minimumAmount,
        @NotBlank @Size(max = 60) String category
) {
}
