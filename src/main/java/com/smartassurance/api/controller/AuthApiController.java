package com.smartassurance.api.controller;

import com.smartassurance.dto.LoginRequest;
import com.smartassurance.dto.RegisterRequest;
import com.smartassurance.dto.UserUpdateDto;
import com.smartassurance.dto.UtilisateurCreateRequest;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.DemandeRepository;
import com.smartassurance.exception.ConflictException;
import com.smartassurance.repository.UtilisateurRepository;
import com.smartassurance.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final UtilisateurRepository utilisateurRepository;
    private final ClientRepository clientRepository;
    private final DemandeRepository demandeRepository;
    private final PasswordEncoder passwordEncoder;
    private final UtilisateurService utilisateurService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthApiController(UtilisateurRepository utilisateurRepository,
                             ClientRepository clientRepository,
                             DemandeRepository demandeRepository,
                             PasswordEncoder passwordEncoder,
                             UtilisateurService utilisateurService) {
        this.utilisateurRepository = utilisateurRepository;
        this.clientRepository = clientRepository;
        this.demandeRepository = demandeRepository;
        this.passwordEncoder = passwordEncoder;
        this.utilisateurService = utilisateurService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Optional<Utilisateur> userOpt = utilisateurRepository.findByUsername(request.getUsername());

        if (userOpt.isPresent() && passwordEncoder.matches(request.getPassword(), userOpt.get().getPassword())) {
            Utilisateur user = userOpt.get();

            // Vérification si le compte est actif
            if (!user.isActif()) {
                return ResponseEntity.status(403).body("Votre compte a été désactivé. Veuillez contacter l'administrateur.");
            }

            ouvrirSession(user, httpRequest, httpResponse);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Connexion réussie");
            response.put("username", user.getUsername());
            response.put("role", user.getRole().name());
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(401).body("Identifiants invalides");
        }
    }

    /** Enregistre l'utilisateur dans la session HTTP : c'est elle que vérifient les règles de SecurityConfig. */
    private void ouvrirSession(Utilisateur user, HttpServletRequest request, HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId(); // évite la fixation de session
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(), null, AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name())));
        securityContextRepository.saveContext(context, request, response);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (utilisateurRepository.findByUsername(request.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("Ce nom d'utilisateur existe déjà.");
        }

        Client client = new Client();
        client.setNom(request.getNom());
        client.setEmail(request.getEmail());
        client.setTelephone(request.getTelephone());
        client.setType(request.getType() != null ? request.getType() : TypeClient.PHYSIQUE);
        client.setDateCreation(LocalDate.now());
        clientRepository.save(client);

        Utilisateur user = new Utilisateur();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setRole(Role.CLIENT);
        user.setClient(client);
        user.setActif(true);
        utilisateurRepository.save(user);

        return ResponseEntity.ok("Compte client créé avec succès");
    }

    @GetMapping("/utilisateurs")
    public List<Utilisateur> getAllUtilisateurs() {
        return utilisateurRepository.findAll();
    }

    // Création par l'administrateur, avec choix du rôle (/register, public, ne crée que des clients)
    @PostMapping("/utilisateurs")
    public ResponseEntity<?> createUtilisateur(@Valid @RequestBody UtilisateurCreateRequest request) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(utilisateurService.create(request));
        } catch (ConflictException e) {
            // Message en texte brut, comme les autres endpoints de ce contrôleur : l'écran admin l'affiche tel quel
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @PutMapping("/utilisateurs/{id}")
    public ResponseEntity<?> updateUtilisateur(@PathVariable Long id, @Valid @RequestBody UserUpdateDto updateReq) {
        Optional<Utilisateur> opt = utilisateurRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Utilisateur user = opt.get();

        if (updateReq.getUsername() != null && !updateReq.getUsername().equals(user.getUsername())) {
            Optional<Utilisateur> existing = utilisateurRepository.findByUsername(updateReq.getUsername());
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                return ResponseEntity.badRequest().body("Ce nom d'utilisateur est déjà utilisé.");
            }
            user.setUsername(updateReq.getUsername());
        }

        if (updateReq.getEmail() != null) user.setEmail(updateReq.getEmail());
        if (updateReq.getRole() != null) user.setRole(updateReq.getRole());

        if (updateReq.getPassword() != null && !updateReq.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(updateReq.getPassword()));
        }

        try {
            utilisateurRepository.save(user);
            return ResponseEntity.ok("Utilisateur mis à jour avec succès");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @DeleteMapping("/utilisateurs/{id}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> deleteUtilisateur(@PathVariable Long id) {
        Optional<Utilisateur> opt = utilisateurRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Utilisateur user = opt.get();
        user.setActif(false);
        utilisateurRepository.save(user);

        if (user.getClient() != null) {
            List<DemandeRemboursement> demandes = demandeRepository.findByClientId(user.getClient().getId());
            for (DemandeRemboursement d : demandes) {
                if (d.getStatut() == StatutDemande.EN_ATTENTE) {
                    d.setStatut(StatutDemande.REJETEE);
                    d.setDateTraitement(LocalDateTime.now());
                    d.setAvisIA("Demande rejetée automatiquement car le compte du client a été désactivé par l'administrateur.");
                    demandeRepository.save(d);
                }
            }
        }

        return ResponseEntity.ok("Utilisateur désactivé et demandes rejetées.");
    }
}