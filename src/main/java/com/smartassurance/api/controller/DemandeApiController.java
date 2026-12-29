package com.smartassurance.api.controller;

import com.smartassurance.dto.DemandeDto;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.enums.StatutDemande;
import com.smartassurance.service.DemandeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/demandes")
@CrossOrigin(origins = "http://localhost:5173")
public class DemandeApiController {

    private final DemandeService demandeService;

    public DemandeApiController(DemandeService demandeService) {
        this.demandeService = demandeService;
    }

    // 1. Lister TOUTES les demandes (Pour le Gestionnaire/Admin)
    @GetMapping
    public List<DemandeRemboursement> getAllDemandes() {
        return demandeService.findAll();
    }

    // 2. Lister les demandes d'un CLIENT spécifique
    @GetMapping("/mes-demandes")
    public List<DemandeRemboursement> getMesDemandes(@RequestParam String username) {
        return demandeService.findDemandesByUsername(username);
    }

    // 3. Obtenir une demande spécifique
    @GetMapping("/{id}")
    public ResponseEntity<DemandeRemboursement> getDemandeById(@PathVariable Long id) {
        return ResponseEntity.ok(demandeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<?> createDemande(@Valid @RequestBody DemandeDto demandeDto,
                                           @RequestParam(required = false) String username) {
        // Si le username n'est pas fourni, on met "client" par défaut
        String userToUse = (username != null) ? username : "client";

        try {
            demandeService.save(demandeDto, userToUse);
            return ResponseEntity.ok("Demande créée avec succès");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur lors de la création : " + e.getMessage());
        }
    }

    // 5. Valider une demande
    @PutMapping("/{id}/valider")
    public ResponseEntity<?> validerDemande(@PathVariable Long id) {
        demandeService.changerStatut(id, StatutDemande.VALIDEE);
        return ResponseEntity.ok("Demande validée");
    }

    // 6. Rejeter une demande
    @PutMapping("/{id}/rejeter")
    public ResponseEntity<?> rejeterDemande(@PathVariable Long id) {
        demandeService.changerStatut(id, StatutDemande.REJETEE);
        return ResponseEntity.ok("Demande rejetée");
    }
}