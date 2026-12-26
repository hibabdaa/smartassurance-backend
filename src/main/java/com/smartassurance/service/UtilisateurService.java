package com.smartassurance.service;

import com.smartassurance.dto.UtilisateurCreateRequest;
import com.smartassurance.dto.UtilisateurResponse;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.exception.ConflictException;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              ClientRepository clientRepository,
                              PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Seul un compte CLIENT est rattaché à une fiche client. */
    @Transactional
    public UtilisateurResponse create(UtilisateurCreateRequest request) {
        if (utilisateurRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new ConflictException("Ce nom d'utilisateur existe déjà.");
        }

        Utilisateur user = new Utilisateur();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        user.setActif(true);
        if (request.getRole() == Role.CLIENT) {
            user.setClient(creerFicheClient(request));
        }

        Utilisateur cree = utilisateurRepository.save(user);
        return new UtilisateurResponse(cree.getId(), cree.getUsername(), cree.getEmail(), cree.getRole(), cree.isActif());
    }

    private Client creerFicheClient(UtilisateurCreateRequest request) {
        Client client = new Client();
        client.setNom(request.getNom());
        client.setEmail(request.getEmail());
        client.setType(TypeClient.PHYSIQUE);
        client.setDateCreation(LocalDate.now());
        return clientRepository.save(client);
    }
}
