package com.smartassurance.dto;

import com.smartassurance.entity.enums.TypeRemboursement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class DemandeDto {
    private Long clientId;

    @NotNull
    @Positive
    private BigDecimal montant;

    @NotNull
    private TypeRemboursement type;

    @NotNull
    private LocalDate dateDemande;

    private LocalDate dateSoin;
    private String description;
}