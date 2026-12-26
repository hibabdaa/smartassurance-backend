package com.smartassurance.api.controller;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.entity.enums.TypeRemboursement;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Authentification, gestion des utilisateurs et liste des clients, de HTTP jusqu'à la base. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class AuthClientIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private DemandeRepository demandeRepository;
    @Autowired
    private CommandLineRunner initDatabase;

    @BeforeEach
    void nettoyer() {
        demandeRepository.deleteAll();
        utilisateurRepository.deleteAll();
        clientRepository.deleteAll();
    }

    private ResultActions inscrire(String username, String type) throws Exception {
        String champType = type == null ? "" : ",\"type\":\"" + type + "\"";
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"pwd\",\"nom\":\"Nom " + username
                        + "\",\"email\":\"" + username + "@mail.com\",\"telephone\":\"0600000000\"" + champType + "}"));
    }

    private ResultActions connecter(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private ResultActions modifier(long id, String json) throws Exception {
        return mockMvc.perform(put("/api/auth/utilisateurs/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Utilisateur utilisateur(String username) {
        return utilisateurRepository.findByUsername(username).orElseThrow();
    }

    private Long creerDemande(Client client, StatutDemande statut) {
        DemandeRemboursement demande = new DemandeRemboursement();
        demande.setClient(client);
        demande.setMontant(new BigDecimal("100"));
        demande.setType(TypeRemboursement.SANTE);
        demande.setDateDemande(LocalDate.now());
        demande.setStatut(statut);
        return demandeRepository.save(demande).getId();
    }

    // --- Inscription et connexion ---

    @Test
    void inscriptionPuisConnexion_reussit() throws Exception {
        inscrire("sara", "SOCIETE").andExpect(status().isOk());

        connecter("sara", "pwd")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sara"))
                .andExpect(jsonPath("$.role").value("CLIENT"));
        assertEquals(TypeClient.SOCIETE, utilisateur("sara").getClient().getType());
    }

    @Test
    void inscription_sansType_utilisePhysique() throws Exception {
        inscrire("sara", null).andExpect(status().isOk());

        assertEquals(TypeClient.PHYSIQUE, utilisateur("sara").getClient().getType());
    }

    @Test
    void inscription_usernameExistant_retourne400SansCreerDeClient() throws Exception {
        inscrire("sara", null).andExpect(status().isOk());

        inscrire("sara", null).andExpect(status().isBadRequest());

        assertEquals(1, clientRepository.count());
    }

    @Test
    void connexion_identifiantsInvalides_retourne401() throws Exception {
        inscrire("sara", null).andExpect(status().isOk());

        connecter("sara", "mauvais").andExpect(status().isUnauthorized());
        connecter("inconnu", "pwd").andExpect(status().isUnauthorized());
    }

    // --- Gestion des utilisateurs ---

    @Test
    void listerUtilisateurs_retourneLesComptes() throws Exception {
        inscrire("sara", null);
        inscrire("omar", null);

        mockMvc.perform(get("/api/auth/utilisateurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void modifierUtilisateur_metAJourTousLesChamps() throws Exception {
        inscrire("sara", null);
        long id = utilisateur("sara").getId();

        modifier(id, """
                {"username":"sara2","email":"new@mail.com","password":"nouveau","role":"GESTIONNAIRE"}
                """).andExpect(status().isOk());

        Utilisateur modifie = utilisateurRepository.findById(id).orElseThrow();
        assertEquals("sara2", modifie.getUsername());
        assertEquals("new@mail.com", modifie.getEmail());
        assertEquals(Role.GESTIONNAIRE, modifie.getRole());
        connecter("sara2", "nouveau").andExpect(status().isOk());
    }

    @Test
    void modifierUtilisateur_champsAbsentsOuVides_conserveLesValeurs() throws Exception {
        inscrire("sara", null);
        long id = utilisateur("sara").getId();

        modifier(id, "{}").andExpect(status().isOk());
        modifier(id, "{\"username\":\"sara\",\"password\":\"\"}").andExpect(status().isOk());

        Utilisateur inchange = utilisateur("sara");
        assertEquals("sara@mail.com", inchange.getEmail());
        assertEquals(Role.CLIENT, inchange.getRole());
        connecter("sara", "pwd").andExpect(status().isOk());
    }

    @Test
    void modifierUtilisateur_usernameDejaPris_retourne400() throws Exception {
        inscrire("sara", null);
        inscrire("omar", null);
        long id = utilisateur("sara").getId();

        modifier(id, "{\"username\":\"omar\"}").andExpect(status().isBadRequest());

        assertEquals("sara", utilisateurRepository.findById(id).orElseThrow().getUsername());
    }

    @Test
    void utilisateurInexistant_retourne404() throws Exception {
        modifier(999999, "{}").andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/auth/utilisateurs/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    void desactiverClient_bloqueLaConnexionEtRejetteSesDemandesEnAttente() throws Exception {
        inscrire("sara", null);
        Utilisateur sara = utilisateur("sara");
        Long enAttente = creerDemande(sara.getClient(), StatutDemande.EN_ATTENTE);
        Long validee = creerDemande(sara.getClient(), StatutDemande.VALIDEE);

        mockMvc.perform(delete("/api/auth/utilisateurs/{id}", sara.getId())).andExpect(status().isOk());

        assertFalse(utilisateur("sara").isActif());
        connecter("sara", "pwd").andExpect(status().isForbidden());
        DemandeRemboursement rejetee = demandeRepository.findById(enAttente).orElseThrow();
        assertEquals(StatutDemande.REJETEE, rejetee.getStatut());
        assertNotNull(rejetee.getDateTraitement());
        assertEquals(StatutDemande.VALIDEE, demandeRepository.findById(validee).orElseThrow().getStatut());
    }

    @Test
    void desactiverUtilisateurSansClient_reussit() throws Exception {
        Utilisateur gestionnaire = new Utilisateur();
        gestionnaire.setUsername("gest");
        gestionnaire.setPassword("pwd");
        gestionnaire.setRole(Role.GESTIONNAIRE);
        long id = utilisateurRepository.save(gestionnaire).getId();

        mockMvc.perform(delete("/api/auth/utilisateurs/{id}", id)).andExpect(status().isOk());

        assertFalse(utilisateur("gest").isActif());
    }

    // --- Clients ---

    @Test
    void listerClients_retourneLesClientsInscrits() throws Exception {
        mockMvc.perform(get("/api/clients")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        inscrire("sara", null);

        mockMvc.perform(get("/api/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nom").value("Nom sara"));
    }

    // --- Comptes de démonstration (DataInitializer) ---

    @ParameterizedTest
    @CsvSource({"admin,admin123,ADMIN", "gestionnaire,gestion123,GESTIONNAIRE", "client,client123,CLIENT"})
    void compteDeDemo_surBaseVide_peutSeConnecter(String username, String password, String role) throws Exception {
        initDatabase.run();

        connecter(username, password)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value(role));
    }

    // --- Création d'un compte par l'administrateur ---

    private ResultActions creerCompte(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/utilisateurs").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @ParameterizedTest
    @CsvSource({"GESTIONNAIRE", "ADMIN"})
    void creerCompteInterne_retourne201EtPermetLaConnexion(String role) throws Exception {
        // Corps envoyé par /admin/utilisateurs : pas de nom pour ces rôles
        creerCompte("{\"username\":\"gest2\",\"password\":\"pwd\",\"email\":\"g@mail.com\",\"role\":\"" + role + "\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value(role))
                .andExpect(jsonPath("$.password").doesNotExist());

        connecter("gest2", "pwd").andExpect(status().isOk()).andExpect(jsonPath("$.role").value(role));
        assertEquals(0, clientRepository.count());
    }

    @Test
    void creerCompteClient_creeAussiSaFiche() throws Exception {
        creerCompte("{\"username\":\"tech\",\"password\":\"pwd\",\"role\":\"CLIENT\",\"nom\":\"SARL Tech\"}")
                .andExpect(status().isCreated());

        assertEquals("SARL Tech", utilisateur("tech").getClient().getNom());
    }

    @Test
    void creerCompte_invalideOuEnDouble_estRefuse() throws Exception {
        creerCompte("{\"username\":\"tech\",\"password\":\"pwd\",\"role\":\"CLIENT\"}").andExpect(status().isBadRequest());
        creerCompte("{\"username\":\"\",\"password\":\"pwd\",\"role\":\"ADMIN\"}").andExpect(status().isBadRequest());
        assertEquals(0, utilisateurRepository.count());

        inscrire("sara", null);
        creerCompte("{\"username\":\"sara\",\"password\":\"pwd\",\"role\":\"ADMIN\"}")
                .andExpect(status().isConflict())
                .andExpect(content().string("Ce nom d'utilisateur existe déjà."));
        assertEquals(1, utilisateurRepository.count());
    }
}
