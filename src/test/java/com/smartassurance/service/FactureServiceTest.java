package com.smartassurance.service;

import com.smartassurance.dto.FactureRequest;
import com.smartassurance.dto.FactureResponse;
import com.smartassurance.entity.Facture;
import com.smartassurance.entity.enums.StatutFacture;
import com.smartassurance.exception.ConflictException;
import com.smartassurance.repository.FactureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FactureServiceTest {

    @Mock
    private FactureRepository factureRepository;

    @InjectMocks
    private FactureService factureService;

    private Facture facture;

    @BeforeEach
    void setUp() {
        facture = new Facture();
        facture.setId(1L);
        facture.setReference("FAC-001");
        facture.setMontantHt(new BigDecimal("1000"));
        facture.setTauxTva(new BigDecimal("20"));
        facture.setMontantTtc(new BigDecimal("1200.00"));
        facture.setDateCreation(LocalDateTime.now());
        facture.setClientId(42L);
    }

    private void givenFactureAvecStatut(StatutFacture statut) {
        facture.setStatut(statut);
        when(factureRepository.findById(1L)).thenReturn(Optional.of(facture));
    }

    private void givenSaveRetourneArgument() {
        when(factureRepository.save(any(Facture.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // a)
    @Test
    void create_calculeMontantTtc() {
        givenSaveRetourneArgument();
        FactureRequest request = new FactureRequest("FAC-001", new BigDecimal("1000"), new BigDecimal("20"), 42L);

        FactureResponse response = factureService.create(request);

        assertEquals(0, new BigDecimal("1200").compareTo(response.getMontantTtc()));
        assertEquals(StatutFacture.BROUILLON, response.getStatut());
        assertNotNull(response.getDateCreation());
        assertEquals(42L, response.getClientId());

        ArgumentCaptor<Facture> captor = ArgumentCaptor.forClass(Facture.class);
        verify(factureRepository).save(captor.capture());
        assertEquals(0, new BigDecimal("1200").compareTo(captor.getValue().getMontantTtc()));
    }

    // b)
    @Test
    void emettre_depuisBrouillon_reussit() {
        givenFactureAvecStatut(StatutFacture.BROUILLON);
        givenSaveRetourneArgument();

        FactureResponse response = factureService.emettre(1L);

        assertEquals(StatutFacture.EMISE, response.getStatut());
        assertNotNull(response.getDateEmission());
        verify(factureRepository).save(facture);
    }

    // c)
    @Test
    void emettre_depuisEmise_leveIllegalStateException() {
        givenFactureAvecStatut(StatutFacture.EMISE);

        assertThrows(IllegalStateException.class, () -> factureService.emettre(1L));
        verify(factureRepository, never()).save(any());
    }

    // d)
    @Test
    void payer_depuisEmise_reussit() {
        givenFactureAvecStatut(StatutFacture.EMISE);
        givenSaveRetourneArgument();

        FactureResponse response = factureService.payer(1L);

        assertEquals(StatutFacture.PAYEE, response.getStatut());
        assertNotNull(response.getDatePaiement());
        verify(factureRepository).save(facture);
    }

    // e)
    @Test
    void payer_depuisBrouillon_leveIllegalStateException() {
        givenFactureAvecStatut(StatutFacture.BROUILLON);

        assertThrows(IllegalStateException.class, () -> factureService.payer(1L));
        verify(factureRepository, never()).save(any());
    }

    // f)
    @Test
    void annuler_depuisBrouillon_reussit() {
        givenFactureAvecStatut(StatutFacture.BROUILLON);
        givenSaveRetourneArgument();

        assertEquals(StatutFacture.ANNULEE, factureService.annuler(1L).getStatut());
    }

    // g)
    @Test
    void annuler_depuisEmise_reussit() {
        givenFactureAvecStatut(StatutFacture.EMISE);
        givenSaveRetourneArgument();

        assertEquals(StatutFacture.ANNULEE, factureService.annuler(1L).getStatut());
    }

    // h)
    @Test
    void annuler_depuisPayee_leveIllegalStateException() {
        givenFactureAvecStatut(StatutFacture.PAYEE);

        assertThrows(IllegalStateException.class, () -> factureService.annuler(1L));
        verify(factureRepository, never()).save(any());
    }

    // Couverture des méthodes de lecture (invariant AGENTS.md)
    @Test
    void findAll_retourneToutesLesFactures() {
        when(factureRepository.findAll()).thenReturn(List.of(facture));

        List<FactureResponse> result = factureService.findAll();

        assertEquals(1, result.size());
        assertEquals("FAC-001", result.get(0).getReference());
    }

    @Test
    void findById_existante_retourneFacture() {
        givenFactureAvecStatut(StatutFacture.BROUILLON);

        FactureResponse response = factureService.findById(1L);

        assertEquals(1L, response.getId());
        assertEquals("FAC-001", response.getReference());
    }

    @Test
    void findById_inexistante_leveNoSuchElementException() {
        when(factureRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> factureService.findById(99L));
    }

    @Test
    void create_referenceExistante_leveConflictException() {
        when(factureRepository.existsByReference("FAC-001")).thenReturn(true);
        FactureRequest request = new FactureRequest("FAC-001", new BigDecimal("1000"), new BigDecimal("20"), 42L);

        assertThrows(ConflictException.class, () -> factureService.create(request));
        verify(factureRepository, never()).save(any());
    }
}
