package com.smartassurance.service;

import com.smartassurance.dto.DemandeDto;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.NiveauRisque;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.exception.ResourceNotFoundException;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DemandeService {

    private final DemandeRepository demandeRepository;
    private final ClientRepository clientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final RiskRuleEngine riskRuleEngine;
    private final FraudAgentService fraudAgentService;

    public DemandeService(DemandeRepository demandeRepository,
                          ClientRepository clientRepository,
                          UtilisateurRepository utilisateurRepository,
                          RiskRuleEngine riskRuleEngine,
                          FraudAgentService fraudAgentService) {
        this.demandeRepository = demandeRepository;
        this.clientRepository = clientRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.riskRuleEngine = riskRuleEngine;
        this.fraudAgentService = fraudAgentService;
    }

    public List<DemandeRemboursement> findAll() {
        return demandeRepository.findAll();
    }

    public void save(DemandeDto dto, String username) {
        DemandeRemboursement demande = new DemandeRemboursement();

        Utilisateur user = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        Client client = user.getClient();
        if (client == null) {
            client = clientRepository.findById(dto.getClientId())
                    .orElseThrow(() -> new RuntimeException("Client introuvable"));
        }

        demande.setClient(client);
        demande.setMontant(dto.getMontant());
        demande.setType(dto.getType());
        demande.setDateDemande(dto.getDateDemande());
        demande.setDateSoin(dto.getDateSoin());
        demande.setDescription(dto.getDescription());
        demande.setStatut(StatutDemande.EN_ATTENTE);
        demande.setCreePar(user);

        // 1. Calcul du score avec les règles métier (R1 à R6)
        int scoreRegles = riskRuleEngine.calculerScoreRegles(demande);
        demande.setScoreRegles(scoreRegles);
        demande.setScoreFinal(scoreRegles);
        demande.setScoreIA(0);

        // 2. Détermination du niveau de risque
        if (scoreRegles >= 70) {
            demande.setNiveauRisque(NiveauRisque.ELEVE);
        } else if (scoreRegles >= 40) {
            demande.setNiveauRisque(NiveauRisque.MOYEN);
        } else {
            demande.setNiveauRisque(NiveauRisque.FAIBLE);
        }

        // 3. Préparation du contexte pour l'IA
        StringBuilder contexte = new StringBuilder();

        // --- Ajout de la description dans le contexte ---
        if (demande.getDescription() == null || demande.getDescription().trim().isEmpty()) {
            contexte.append("- ATTENTION : Aucune description n'a été fournie par le client.\n");
        } else if (demande.getDescription().trim().length() < 10) {
            contexte.append("- ATTENTION : La description fournie est très courte (moins de 10 caractères), ce qui peut être suspect.\n");
        } else {
            contexte.append("- La description fournie est : \"").append(demande.getDescription()).append("\"\n");
        }

        // Vérification des doublons
        List<DemandeRemboursement> doublons = demandeRepository.findDoublons(
                client.getId(), demande.getMontant(), demande.getType(), LocalDate.now().minusDays(30));
        if (!doublons.isEmpty()) {
            contexte.append("- ATTENTION : Un doublon a été détecté (même client, même montant, même type dans les 30 derniers jours).\n");
        } else {
            contexte.append("- Aucun doublon détecté.\n");
        }

        // Vérification de la fréquence
        long demandesRecentes = demandeRepository.countDemandesRecentes(client.getId(), LocalDate.now().minusDays(30));
        if (demandesRecentes > 3) {
            contexte.append("- ATTENTION : Le client a soumis ").append(demandesRecentes).append(" demandes au cours des 30 derniers jours.\n");
        } else {
            contexte.append("- Fréquence des demandes normale.\n");
        }

        // Vérification de la moyenne du type
        BigDecimal moyenne = demandeRepository.findAverageMontantByType(demande.getType());
        if (moyenne != null && moyenne.compareTo(BigDecimal.ZERO) > 0) {
            if (demande.getMontant().compareTo(moyenne.multiply(new BigDecimal("2"))) > 0) {
                contexte.append("- ATTENTION : Le montant est plus de 2 fois supérieur à la moyenne du type.\n");
            }
        }

        // Vérification de l'historique de rejet
        long rejets = demandeRepository.countRejetsClient(client.getId());
        if (rejets >= 2) {
            contexte.append("- ATTENTION : Ce client a déjà eu ").append(rejets).append(" demandes rejetées.\n");
        } else {
            contexte.append("- Le client n'a pas d'historique de rejet significatif.\n");
        }

        // Vérification des données manquantes
        if (demande.getDateSoin() == null) {
            contexte.append("- ATTENTION : La date de soin est manquante.\n");
        }

        // 4. Appel de l'Agent IA avec le contexte enrichi
        String avisIA = fraudAgentService.analyserDemande(demande, contexte.toString());
        demande.setAvisIA(avisIA);

        demandeRepository.save(demande);
    }

    public void changerStatut(Long id, StatutDemande statut) {
        DemandeRemboursement demande = demandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));
        demande.setStatut(statut);
        demande.setDateTraitement(LocalDateTime.now());
        demandeRepository.save(demande);
    }

    public DemandeRemboursement findById(Long id) {
        return demandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));
    }

    public List<DemandeRemboursement> findDemandesByUsername(String username) {
        Utilisateur user = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
        if (user.getClient() != null) {
            return demandeRepository.findByClientId(user.getClient().getId());
        }
        return List.of();
    }
}