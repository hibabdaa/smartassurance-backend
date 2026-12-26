package com.smartassurance.service;

import com.smartassurance.dto.FactureRequest;
import com.smartassurance.dto.FactureResponse;
import com.smartassurance.entity.Facture;
import com.smartassurance.entity.enums.StatutFacture;
import com.smartassurance.exception.ConflictException;
import com.smartassurance.repository.FactureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class FactureService {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final FactureRepository factureRepository;

    public FactureService(FactureRepository factureRepository) {
        this.factureRepository = factureRepository;
    }

    @Transactional
    public FactureResponse create(FactureRequest request) {
        if (factureRepository.existsByReference(request.getReference())) {
            throw new ConflictException("Une facture existe déjà avec la référence : " + request.getReference());
        }
        Facture facture = new Facture();
        facture.setReference(request.getReference());
        facture.setMontantHt(request.getMontantHt());
        facture.setTauxTva(request.getTauxTva());
        facture.setMontantTtc(calculerMontantTtc(request.getMontantHt(), request.getTauxTva()));
        facture.setStatut(StatutFacture.BROUILLON);
        facture.setDateCreation(LocalDateTime.now());
        facture.setClientId(request.getClientId());
        return toResponse(factureRepository.save(facture));
    }

    @Transactional
    public FactureResponse emettre(Long id) {
        Facture facture = getFacture(id);
        if (facture.getStatut() != StatutFacture.BROUILLON) {
            throw new IllegalStateException(
                    "Seule une facture BROUILLON peut être émise (statut actuel : " + facture.getStatut() + ")");
        }
        facture.setStatut(StatutFacture.EMISE);
        facture.setDateEmission(LocalDateTime.now());
        return toResponse(factureRepository.save(facture));
    }

    @Transactional
    public FactureResponse payer(Long id) {
        Facture facture = getFacture(id);
        if (facture.getStatut() != StatutFacture.EMISE) {
            throw new IllegalStateException(
                    "Seule une facture EMISE peut être payée (statut actuel : " + facture.getStatut() + ")");
        }
        facture.setStatut(StatutFacture.PAYEE);
        facture.setDatePaiement(LocalDateTime.now());
        return toResponse(factureRepository.save(facture));
    }

    @Transactional
    public FactureResponse annuler(Long id) {
        Facture facture = getFacture(id);
        if (facture.getStatut() != StatutFacture.BROUILLON && facture.getStatut() != StatutFacture.EMISE) {
            throw new IllegalStateException(
                    "Seule une facture BROUILLON ou EMISE peut être annulée (statut actuel : " + facture.getStatut() + ")");
        }
        facture.setStatut(StatutFacture.ANNULEE);
        return toResponse(factureRepository.save(facture));
    }

    @Transactional(readOnly = true)
    public List<FactureResponse> findAll() {
        return factureRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FactureResponse findById(Long id) {
        return toResponse(getFacture(id));
    }

    private Facture getFacture(Long id) {
        return factureRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Facture introuvable : " + id));
    }

    private BigDecimal calculerMontantTtc(BigDecimal montantHt, BigDecimal tauxTva) {
        // montantTtc = montantHt * (1 + tauxTva / 100)
        BigDecimal coefficient = BigDecimal.ONE.add(tauxTva.divide(CENT));
        return montantHt.multiply(coefficient).setScale(2, RoundingMode.HALF_UP);
    }

    private FactureResponse toResponse(Facture facture) {
        return new FactureResponse(
                facture.getId(),
                facture.getReference(),
                facture.getMontantHt(),
                facture.getTauxTva(),
                facture.getMontantTtc(),
                facture.getStatut(),
                facture.getDateCreation(),
                facture.getDateEmission(),
                facture.getDatePaiement(),
                facture.getClientId()
        );
    }
}
