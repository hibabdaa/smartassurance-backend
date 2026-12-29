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
import java.util.List;
import java.util.regex.Pattern;

@Service
public class UtilisateurService {

    private static final Pattern HASH_BCRYPT = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");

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

    /** Hache les mots de passe encore stockés en clair ; sans effet sur ceux qui sont déjà en BCrypt. */
    @Transactional
    public void hacherMotsDePasseEnClair() {
        List<Utilisateur> enClair = utilisateurRepository.findAll().stream()
                .filter(user -> !HASH_BCRYPT.matcher(user.getPassword()).matches())
                .toList();
        enClair.forEach(user -> user.setPassword(passwordEncoder.encode(user.getPassword())));
        utilisateurRepository.saveAll(enClair);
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
