package com.smartassurance.config;

import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Règles d'accès avec de vraies sessions, ouvertes par /api/auth/login (aucun utilisateur simulé). */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private DemandeRepository demandeRepository;
    @Autowired
    private CommandLineRunner initDatabase;

    @BeforeEach
    void creerLesComptesDeDemo() throws Exception {
        demandeRepository.deleteAll();
        utilisateurRepository.deleteAll();
        initDatabase.run();
    }

    private MockHttpSession connecter(String username, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /api/auth/utilisateurs, 200, 403, 403",
            "DELETE, /api/auth/utilisateurs/999999, 404, 403, 403",
            "GET, /api/clients, 200, 200, 403",
            "GET, /api/factures, 200, 200, 403",
            "GET, /api/demandes, 200, 200, 403",
            "PUT, /api/demandes/999999/valider, 404, 404, 403",
            "GET, /api/demandes/mes-demandes?username=client, 200, 200, 200"
    })
    void acces_selonLeRole(String methode, String url, int admin, int gestionnaire, int client) throws Exception {
        HttpMethod methodeHttp = HttpMethod.valueOf(methode);
        mockMvc.perform(request(methodeHttp, url)).andExpect(status().isUnauthorized());
        mockMvc.perform(request(methodeHttp, url).session(connecter("admin", "admin123")))
                .andExpect(status().is(admin));
        mockMvc.perform(request(methodeHttp, url).session(connecter("gestionnaire", "gestion123")))
                .andExpect(status().is(gestionnaire));
        mockMvc.perform(request(methodeHttp, url).session(connecter("client", "client123")))
                .andExpect(status().is(client));
    }

    @Test
    void listeDesUtilisateurs_neContientPasLesMotsDePasse() throws Exception {
        mockMvc.perform(get("/api/auth/utilisateurs").session(connecter("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").exists())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void connexion_avecSessionExistante_changeSonIdentifiant() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String avant = session.getId();

        mockMvc.perform(post("/api/auth/login").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk());

        assertNotEquals(avant, session.getId());
    }

    @Test
    void deconnexion_invalideLaSession() throws Exception {
        MockHttpSession session = connecter("admin", "admin123");

        mockMvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isNoContent());

        assertTrue(session.isInvalid());
    }

    @Test
    void ancienCompteEnClair_peutSeConnecterApresLaReprise() throws Exception {
        Utilisateur ancien = new Utilisateur();
        ancien.setUsername("ancien");
        ancien.setPassword("enClair");
        ancien.setRole(Role.GESTIONNAIRE);
        utilisateurRepository.save(ancien);

        initDatabase.run();

        assertNotEquals("enClair", utilisateurRepository.findByUsername("ancien").orElseThrow().getPassword());
        connecter("ancien", "enClair");
    }

    @Test
    void cors_nAccepteQueLeFrontend() throws Exception {
        mockMvc.perform(options("/api/demandes").header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        mockMvc.perform(options("/api/demandes").header("Origin", "https://site-malveillant.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({"/api/auth/login", "/api/auth/register"})
    void corpsInvalide_retourne400EnTexte(String url) throws Exception {
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"pwd\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("username : ")));
    }

    @Test
    void demandeInvalide_retourne400() throws Exception {
        mockMvc.perform(post("/api/demandes").session(connecter("client", "client123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"montant\":-5,\"type\":\"SANTE\",\"dateDemande\":\"2026-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("montant : ")));
    }
}
