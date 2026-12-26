package com.smartassurance.service;

import com.smartassurance.dto.DemandeDto;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.NiveauRisque;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.entity.enums.TypeRemboursement;
import com.smartassurance.exception.ResourceNotFoundException;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemandeServiceTest {

    @Mock
    private DemandeRepository demandeRepository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private RiskRuleEngine riskRuleEngine;
    @Mock
    private FraudAgentService fraudAgentService;
    @InjectMocks
    private DemandeService service;

    private Client client;
    private Utilisateur user;
    private DemandeDto dto;

    @BeforeEach
    void setUp() {
        client = new Client();
        client.setId(7L);
        user = new Utilisateur();
        user.setClient(client);
        dto = new DemandeDto();
        dto.setMontant(new BigDecimal("1000"));
        dto.setType(TypeRemboursement.SANTE);
        dto.setDateDemande(LocalDate.now());
        dto.setDateSoin(LocalDate.now());
        dto.setDescription("Consultation cardiologue");
    }

    private void givenUtilisateur() {
        when(utilisateurRepository.findByUsername("sara")).thenReturn(Optional.of(user));
    }

    private DemandeRemboursement enregistrer() {
        service.save(dto, "sara");
        ArgumentCaptor<DemandeRemboursement> captor = ArgumentCaptor.forClass(DemandeRemboursement.class);
        verify(demandeRepository).save(captor.capture());
        return captor.getValue();
    }

    private String contexteTransmis() {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(fraudAgentService).analyserDemande(any(), captor.capture());
        return captor.getValue();
    }

    @ParameterizedTest
    @CsvSource({"39,FAIBLE", "40,MOYEN", "69,MOYEN", "70,ELEVE"})
    void save_determineLeNiveauDeRisqueSelonLeScore(int score, NiveauRisque attendu) {
        givenUtilisateur();
        when(riskRuleEngine.calculerScoreRegles(any())).thenReturn(score);

        DemandeRemboursement demande = enregistrer();

        assertEquals(score, demande.getScoreFinal());
        assertEquals(attendu, demande.getNiveauRisque());
    }

    @Test
    void save_sansAnomalie_contexteNeutre() {
        givenUtilisateur();
        when(fraudAgentService.analyserDemande(any(), any())).thenReturn("RAS");

        DemandeRemboursement demande = enregistrer();

        assertEquals("RAS", demande.getAvisIA());
        assertSame(user, demande.getCreePar());
        String contexte = contexteTransmis();
        assertFalse(contexte.contains("ATTENTION"));
        assertTrue(contexte.contains("Consultation cardiologue"));
    }

    @Test
    void save_avecToutesLesAnomalies_lesSignaleALIA() {
        givenUtilisateur();
        dto.setDescription("court");
        dto.setDateSoin(null);
        when(demandeRepository.findDoublons(any(), any(), any(), any())).thenReturn(List.of(new DemandeRemboursement()));
        when(demandeRepository.countDemandesRecentes(any(), any())).thenReturn(5L);
        when(demandeRepository.findAverageMontantByType(any())).thenReturn(new BigDecimal("100"));
        when(demandeRepository.countRejetsClient(7L)).thenReturn(3L);

        enregistrer();

        String contexte = contexteTransmis();
        assertTrue(contexte.contains("très courte"));
        assertTrue(contexte.contains("Un doublon a été détecté"));
        assertTrue(contexte.contains("5 demandes"));
        assertTrue(contexte.contains("2 fois supérieur"));
        assertTrue(contexte.contains("3 demandes rejetées"));
        assertTrue(contexte.contains("date de soin est manquante"));
    }

    @Test
    void save_descriptionAbsente_leSignaleALIA() {
        givenUtilisateur();
        dto.setDescription(null);
        // Montant dans la moyenne : pas d'alerte sur le montant
        when(demandeRepository.findAverageMontantByType(any())).thenReturn(new BigDecimal("1000"));

        enregistrer();

        String contexte = contexteTransmis();
        assertTrue(contexte.contains("Aucune description"));
        assertFalse(contexte.contains("2 fois supérieur"));
    }

    @Test
    void save_utilisateurSansClient_utiliseLeClientDuDto() {
        givenUtilisateur();
        user.setClient(null);
        dto.setClientId(7L);
        when(clientRepository.findById(7L)).thenReturn(Optional.of(client));

        assertSame(client, enregistrer().getClient());
    }

    @Test
    void save_clientIntrouvable_leveUneException() {
        givenUtilisateur();
        user.setClient(null);
        dto.setClientId(8L);
        when(clientRepository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> service.save(dto, "sara"));
        verify(demandeRepository, never()).save(any());
    }

    @Test
    void changerStatut_metAJourStatutEtDate() {
        DemandeRemboursement demande = new DemandeRemboursement();
        when(demandeRepository.findById(1L)).thenReturn(Optional.of(demande));

        service.changerStatut(1L, StatutDemande.VALIDEE);

        assertEquals(StatutDemande.VALIDEE, demande.getStatut());
        assertNotNull(demande.getDateTraitement());
        verify(demandeRepository).save(demande);
    }

    @Test
    void demandeOuUtilisateurIntrouvable_leveUneException() {
        when(demandeRepository.findById(1L)).thenReturn(Optional.empty());
        when(utilisateurRepository.findByUsername("x")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(1L));
        assertThrows(ResourceNotFoundException.class, () -> service.changerStatut(1L, StatutDemande.VALIDEE));
        assertThrows(RuntimeException.class, () -> service.findDemandesByUsername("x"));
    }

    @Test
    void findAll_retourneLesDemandes() {
        when(demandeRepository.findAll()).thenReturn(List.of());

        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void findDemandesByUsername_filtreParClientOuRetourneVide() {
        givenUtilisateur();
        DemandeRemboursement demande = new DemandeRemboursement();
        when(demandeRepository.findByClientId(7L)).thenReturn(List.of(demande));

        assertEquals(1, service.findDemandesByUsername("sara").size());
        user.setClient(null);
        assertTrue(service.findDemandesByUsername("sara").isEmpty());
    }
}
