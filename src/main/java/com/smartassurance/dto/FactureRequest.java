package com.smartassurance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FactureRequest {

    @NotBlank
    private String reference;

    @NotNull
    @Positive
    private BigDecimal montantHt;

    @NotNull
    @PositiveOrZero
    private BigDecimal tauxTva;

    @NotNull
    private Long clientId;
}
