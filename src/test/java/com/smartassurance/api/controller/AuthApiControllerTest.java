package com.smartassurance.api.controller;

import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.repository.UtilisateurRepository;
import com.smartassurance.service.UtilisateurService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthApiController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private ClientRepository clientRepository;

    @MockitoBean
    private DemandeRepository demandeRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @Test
    void testLoginSuccess() throws Exception {
        Utilisateur user = new Utilisateur();
        user.setUsername("admin");
        user.setPassword("admin123");
        user.setRole(Role.ADMIN);
        user.setActif(true);

        Mockito.when(utilisateurRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        Mockito.when(passwordEncoder.matches("admin123", "admin123")).thenReturn(true);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void modifierUtilisateur_erreurEnBase_retourne400() throws Exception {
        Mockito.when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(new Utilisateur()));
        Mockito.when(utilisateurRepository.save(Mockito.any())).thenThrow(new RuntimeException("contrainte violée"));

        mockMvc.perform(put("/api/auth/utilisateurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}