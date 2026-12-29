package com.smartassurance.service;

import com.smartassurance.dto.UtilisateurCreateRequest;
import com.smartassurance.dto.UtilisateurResponse;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.exception.ConflictException;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UtilisateurServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UtilisateurService service;

    private UtilisateurCreateRequest requete(Role role) {
        UtilisateurCreateRequest request = new UtilisateurCreateRequest();
        request.setUsername("nouveau");
        request.setPassword("pwd");
        request.setEmail("nouveau@mail.com");
        request.setRole(role);
        return request;
    }

    private Utilisateur utilisateurEnregistre() {
        ArgumentCaptor<Utilisateur> captor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(captor.capture());
        return captor.getValue();
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"GESTIONNAIRE", "ADMIN"})
    void create_compteInterne_sansFicheClient(Role role) {
        when(passwordEncoder.encode("pwd")).thenReturn("encodé");
        when(utilisateurRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UtilisateurResponse response = service.create(requete(role));

        assertEquals(role, response.getRole());
        assertTrue(response.isActif());
        Utilisateur user = utilisateurEnregistre();
        assertEquals("encodé", user.getPassword());
        assertNull(user.getClient());
        verifyNoInteractions(clientRepository);
    }

    @Test
    void create_client_creeEtRattacheSaFiche() {
        when(clientRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(utilisateurRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        UtilisateurCreateRequest request = requete(Role.CLIENT);
        request.setNom("SARL Tech");

        service.create(request);

        Client client = utilisateurEnregistre().getClient();
        assertEquals("SARL Tech", client.getNom());
        assertEquals("nouveau@mail.com", client.getEmail());
    }

    @Test
    void hacherMotsDePasseEnClair_ignoreLesMotsDePasseDejaHaches() {
        String hash = "$2a$10$" + "a".repeat(53);
        Utilisateur ancien = new Utilisateur();
        ancien.setPassword("pwd");
        Utilisateur recent = new Utilisateur();
        recent.setPassword(hash);
        when(utilisateurRepository.findAll()).thenReturn(List.of(ancien, recent));
        when(passwordEncoder.encode("pwd")).thenReturn("encodé");

        service.hacherMotsDePasseEnClair();

        assertEquals("encodé", ancien.getPassword());
        assertEquals(hash, recent.getPassword());
        verify(utilisateurRepository).saveAll(List.of(ancien));
    }

    @Test
    void create_usernameExistant_leveConflictException() {
        when(utilisateurRepository.findByUsername("nouveau")).thenReturn(Optional.of(new Utilisateur()));

        assertThrows(ConflictException.class, () -> service.create(requete(Role.GESTIONNAIRE)));
        verify(utilisateurRepository, never()).save(any());
    }
}
