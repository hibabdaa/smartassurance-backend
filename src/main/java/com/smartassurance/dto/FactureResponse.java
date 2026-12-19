package com.smartassurance.dto;

import com.smartassurance.entity.enums.StatutFacture;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FactureResponse {
    private Long id;
    private String reference;
    private BigDecimal montantHt;
    private BigDecimal tauxTva;
    private BigDecimal montantTtc;
    private StatutFacture statut;
    private LocalDateTime dateCreation;
    private LocalDateTime dateEmission;
    private LocalDateTime datePaiement;
    private Long clientId;
}
