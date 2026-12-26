package com.smartassurance.service;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.enums.TypeRemboursement;
import com.smartassurance.repository.DemandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Sans configuration, le repository simulé répond : pas de moyenne, pas de doublon, 0 demande, 0 rejet. */
@ExtendWith(MockitoExtension.class)
class RiskRuleEngineTest {

    @Mock
    private DemandeRepository demandeRepository;
    @InjectMocks
    private RiskRuleEngine engine;

    private DemandeRemboursement demande;

    @BeforeEach
    void setUp() {
        Client client = new Client();
        client.setId(1L);
        demande = new DemandeRemboursement();
        demande.setClient(client);
        demande.setMontant(new BigDecimal("1000"));
        demande.setType(TypeRemboursement.AUTO);
        demande.setDateSoin(LocalDate.now());
        demande.setDescription("Réparation pare-brise");
    }

    private int score() {
        return engine.calculerScoreRegles(demande);
    }

    @ParameterizedTest
    @CsvSource({"1000,0", "5000,0", "5000.01,15"})
    void r1_montantStrictementSuperieurA5000(String montant, int attendu) {
        demande.setMontant(new BigDecimal(montant));
        assertEquals(attendu, score());
    }

    @ParameterizedTest
    @CsvSource({"0,0", "500,0", "499,20"})
    void r2_montantSuperieurAuDoubleDeLaMoyenne(String moyenne, int attendu) {
        when(demandeRepository.findAverageMontantByType(TypeRemboursement.AUTO)).thenReturn(new BigDecimal(moyenne));
        assertEquals(attendu, score());
    }

    @Test
    void r3_doublon() {
        when(demandeRepository.findDoublons(eq(1L), any(), any(), any())).thenReturn(List.of(new DemandeRemboursement()));
        assertEquals(20, score());
    }

    @ParameterizedTest
    @CsvSource({"3,0", "4,20"})
    void r4_plusDeTroisDemandesRecentes(long nombre, int attendu) {
        when(demandeRepository.countDemandesRecentes(eq(1L), any())).thenReturn(nombre);
        assertEquals(attendu, score());
    }

    @Test
    void r5_donneesIncompletes() {
        demande.setDescription("  ");
        assertEquals(10, score());
        demande.setDescription(null);
        assertEquals(10, score());
        demande.setDescription("Réparation");
        demande.setDateSoin(null);
        assertEquals(10, score());
    }

    @ParameterizedTest
    @CsvSource({"1,0", "2,15"})
    void r6_historiqueDeRejets(long rejets, int attendu) {
        when(demandeRepository.countRejetsClient(1L)).thenReturn(rejets);
        assertEquals(attendu, score());
    }

    @Test
    void toutesLesRegles_scoreMaximal100() {
        demande.setMontant(new BigDecimal("6000"));
        demande.setDateSoin(null);
        when(demandeRepository.findAverageMontantByType(any())).thenReturn(BigDecimal.TEN);
        when(demandeRepository.findDoublons(any(), any(), any(), any())).thenReturn(List.of(new DemandeRemboursement()));
        when(demandeRepository.countDemandesRecentes(any(), any())).thenReturn(4L);
        when(demandeRepository.countRejetsClient(any())).thenReturn(2L);

        assertEquals(100, score());
    }
}
