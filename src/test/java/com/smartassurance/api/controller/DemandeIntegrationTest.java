package com.smartassurance.api.controller;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.NiveauRisque;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.repository.UtilisateurRepository;
import com.smartassurance.service.FraudAgentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Parcours des demandes, règles de risque et requêtes JPQL incluses. Seul l'appel à Ollama est simulé. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "GESTIONNAIRE")
class DemandeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DemandeRepository demandeRepository;
    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private ClientRepository clientRepository;
    @MockitoBean
    private FraudAgentService fraudAgentService;

    @BeforeEach
    void preparer() {
        demandeRepository.deleteAll();
        utilisateurRepository.deleteAll();
        clientRepository.deleteAll();
        creerUtilisateur("client", creerClient("Mohamed Alami"));
        creerUtilisateur("sara", creerClient("Sara"));
        creerUtilisateur("gest", null);
        when(fraudAgentService.analyserDemande(any(), anyString())).thenReturn("Avis simulé");
    }

    private Client creerClient(String nom) {
        Client client = new Client();
        client.setNom(nom);
        client.setType(TypeClient.PHYSIQUE);
        return clientRepository.save(client);
    }

    private void creerUtilisateur(String username, Client client) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(username);
        utilisateur.setPassword("pwd");
        utilisateur.setRole(client == null ? Role.GESTIONNAIRE : Role.CLIENT);
        utilisateur.setClient(client);
        utilisateurRepository.save(utilisateur);
    }

    private ResultActions poster(String username, String montant) throws Exception {
        var requete = post("/api/demandes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"montant\":" + montant + ",\"type\":\"SANTE\",\"dateDemande\":\"" + LocalDate.now()
                        + "\",\"dateSoin\":\"" + LocalDate.now() + "\",\"description\":\"Consultation cardiologue\"}");
        if (username != null) {
            requete.param("username", username);
        }
        return mockMvc.perform(requete);
    }

    private DemandeRemboursement seuleDemande() {
        List<DemandeRemboursement> demandes = demandeRepository.findAll();
        assertEquals(1, demandes.size());
        return demandes.get(0);
    }

    @Test
    void creer_enregistreLaDemandeAvecScoreEtAvis() throws Exception {
        poster("sara", "500").andExpect(status().isOk());

        DemandeRemboursement demande = seuleDemande();
        assertEquals("Sara", demande.getClient().getNom());
        assertEquals(StatutDemande.EN_ATTENTE, demande.getStatut());
        assertEquals(0, demande.getScoreFinal());
        assertEquals(NiveauRisque.FAIBLE, demande.getNiveauRisque());
        assertEquals("Avis simulé", demande.getAvisIA());
    }

    @Test
    void creer_doublonAMontantEleve_augmenteLeScore() throws Exception {
        poster("sara", "6000").andExpect(status().isOk());
        poster("sara", "6000").andExpect(status().isOk());

        // R1 (15) pour la première ; R1 (15) + R3 doublon (20) pour la seconde
        List<Integer> scores = demandeRepository.findAll().stream()
                .map(DemandeRemboursement::getScoreFinal).sorted().toList();
        assertEquals(List.of(15, 35), scores);
    }

    @Test
    void creer_sansUsername_utiliseLeCompteClientParDefaut() throws Exception {
        poster(null, "500").andExpect(status().isOk());

        assertEquals("Mohamed Alami", seuleDemande().getClient().getNom());
    }

    @Test
    void creer_utilisateurInconnu_retourne400() throws Exception {
        poster("inconnu", "500")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Utilisateur introuvable")));

        assertEquals(0, demandeRepository.count());
    }

    @Test
    void lister_retourneToutesLesDemandes() throws Exception {
        poster("sara", "500");
        poster("client", "700");

        mockMvc.perform(get("/api/demandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void mesDemandes_neRetourneQueCellesDuClient() throws Exception {
        poster("sara", "500");
        poster("client", "700");

        mockMvc.perform(get("/api/demandes/mes-demandes").param("username", "sara"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].client.nom").value("Sara"));
        mockMvc.perform(get("/api/demandes/mes-demandes").param("username", "gest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void detail_retourneLaDemande() throws Exception {
        poster("sara", "500");
        Long id = seuleDemande().getId();

        mockMvc.perform(get("/api/demandes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.description").value("Consultation cardiologue"));
    }

    @Test
    void valider_passeLaDemandeAValidee() throws Exception {
        poster("sara", "500");

        mockMvc.perform(put("/api/demandes/{id}/valider", seuleDemande().getId())).andExpect(status().isOk());

        assertEquals(StatutDemande.VALIDEE, seuleDemande().getStatut());
        assertNotNull(seuleDemande().getDateTraitement());
    }

    @Test
    void rejeter_passeLaDemandeARejetee() throws Exception {
        poster("sara", "500");

        mockMvc.perform(put("/api/demandes/{id}/rejeter", seuleDemande().getId())).andExpect(status().isOk());

        assertEquals(StatutDemande.REJETEE, seuleDemande().getStatut());
    }

    @Test
    void demandeInexistante_retourne404() throws Exception {
        mockMvc.perform(get("/api/demandes/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("999999")));
        mockMvc.perform(put("/api/demandes/{id}/valider", 999999)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/demandes/{id}/rejeter", 999999)).andExpect(status().isNotFound());
    }
}
