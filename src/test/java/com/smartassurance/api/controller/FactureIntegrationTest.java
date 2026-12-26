package com.smartassurance.api.controller;

import com.smartassurance.dto.FactureRequest;
import com.smartassurance.entity.Facture;
import com.smartassurance.entity.enums.StatutFacture;
import com.smartassurance.repository.FactureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "GESTIONNAIRE")
class FactureIntegrationTest {

    private static final long ID_INEXISTANT = 999999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FactureRepository factureRepository;

    @BeforeEach
    void nettoyer() {
        factureRepository.deleteAll();
    }

    private ResultActions poster(String reference, String montantHt, String tauxTva, Long clientId) throws Exception {
        FactureRequest request = new FactureRequest(
                reference,
                montantHt == null ? null : new BigDecimal(montantHt),
                tauxTva == null ? null : new BigDecimal(tauxTva),
                clientId);
        return mockMvc.perform(post("/api/factures")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private long creerFacture(String reference) throws Exception {
        String json = poster(reference, "1000", "20", 42L)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private ResultActions action(long id, String action) throws Exception {
        return mockMvc.perform(patch("/api/factures/{id}/{action}", id, action));
    }

    private void verifierStatutEnBase(long id, StatutFacture attendu) {
        Facture facture = factureRepository.findById(id).orElseThrow();
        assertEquals(attendu, facture.getStatut());
    }

    // --- Cas nominaux ---

    @Test
    void creer_retourne201EtCalculeLeTtc() throws Exception {
        poster("FAC-001", "1000", "20", 42L)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.reference").value("FAC-001"))
                .andExpect(jsonPath("$.montantTtc").value(1200.0))
                .andExpect(jsonPath("$.statut").value("BROUILLON"))
                .andExpect(jsonPath("$.dateCreation").isNotEmpty())
                .andExpect(jsonPath("$.clientId").value(42));

        assertEquals(1, factureRepository.count());
    }

    @Test
    void creer_ignoreLeTtcEtLeStatutEnvoyesParLeClient() throws Exception {
        mockMvc.perform(post("/api/factures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reference":"FAC-001","montantHt":1000,"tauxTva":20,"clientId":42,
                                 "montantTtc":1,"statut":"PAYEE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.montantTtc").value(1200.0))
                .andExpect(jsonPath("$.statut").value("BROUILLON"));
    }

    @Test
    void lister_retourneToutesLesFactures() throws Exception {
        creerFacture("FAC-001");
        creerFacture("FAC-002");

        mockMvc.perform(get("/api/factures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].reference", containsInAnyOrder("FAC-001", "FAC-002")));
    }

    @Test
    void lister_sansFacture_retourneListeVide() throws Exception {
        mockMvc.perform(get("/api/factures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void detail_retourneLaFacture() throws Exception {
        long id = creerFacture("FAC-001");

        mockMvc.perform(get("/api/factures/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.reference").value("FAC-001"))
                .andExpect(jsonPath("$.montantTtc").value(1200.0));
    }

    @Test
    void emettre_passeLaFactureAEmise() throws Exception {
        long id = creerFacture("FAC-001");

        action(id, "emettre")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EMISE"))
                .andExpect(jsonPath("$.dateEmission").isNotEmpty());

        verifierStatutEnBase(id, StatutFacture.EMISE);
    }

    @Test
    void payer_passeUneFactureEmiseAPayee() throws Exception {
        long id = creerFacture("FAC-001");
        action(id, "emettre").andExpect(status().isOk());

        action(id, "payer")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PAYEE"))
                .andExpect(jsonPath("$.datePaiement").isNotEmpty());

        verifierStatutEnBase(id, StatutFacture.PAYEE);
    }

    @Test
    void annuler_passeLaFactureAAnnulee() throws Exception {
        long id = creerFacture("FAC-001");

        action(id, "annuler")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));

        verifierStatutEnBase(id, StatutFacture.ANNULEE);
    }

    // --- Cas d'erreur ---

    @Test
    void payer_factureBrouillon_retourne409EtNeChangeRien() throws Exception {
        long id = creerFacture("FAC-001");

        action(id, "payer")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("BROUILLON")));

        verifierStatutEnBase(id, StatutFacture.BROUILLON);
    }

    @Test
    void annuler_facturePayee_retourne409EtNeChangeRien() throws Exception {
        long id = creerFacture("FAC-001");
        action(id, "emettre").andExpect(status().isOk());
        action(id, "payer").andExpect(status().isOk());

        action(id, "annuler").andExpect(status().isConflict());

        verifierStatutEnBase(id, StatutFacture.PAYEE);
    }

    @Test
    void detail_factureInexistante_retourne404() throws Exception {
        mockMvc.perform(get("/api/factures/{id}", ID_INEXISTANT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("999999")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"emettre", "payer", "annuler"})
    void transition_factureInexistante_retourne404(String action) throws Exception {
        action(ID_INEXISTANT, action).andExpect(status().isNotFound());
    }

    @Test
    void creer_payloadInvalide_retourne400EtNEnregistreRien() throws Exception {
        poster("", "1000", "20", 42L).andExpect(status().isBadRequest());
        poster("FAC-001", "-5", "20", 42L).andExpect(status().isBadRequest());
        poster("FAC-001", null, "20", 42L).andExpect(status().isBadRequest());
        poster("FAC-001", "1000", "-1", 42L).andExpect(status().isBadRequest());
        poster("FAC-001", "1000", "20", null).andExpect(status().isBadRequest());

        assertEquals(0, factureRepository.count());
    }

    @Test
    void creer_referenceEnDouble_retourne409EtNEnregistreRien() throws Exception {
        creerFacture("FAC-001");

        poster("FAC-001", "500", "20", 42L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("FAC-001")));

        assertEquals(1, factureRepository.count());
    }
}
