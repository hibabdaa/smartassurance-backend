package com.smartassurance.entity;

import com.smartassurance.entity.enums.StatutFacture;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "facture")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montantHt;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTtc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutFacture statut = StatutFacture.BROUILLON;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    private LocalDateTime dateEmission;

    private LocalDateTime datePaiement;

    @Column(nullable = false)
    private Long clientId;
}
