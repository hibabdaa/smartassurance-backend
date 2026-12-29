package com.smartassurance.dto;

import com.smartassurance.entity.enums.Role;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Création d'un compte par l'administrateur, avec choix du rôle. */
@Data
public class UtilisateurCreateRequest {

    @NotBlank
    private String username;

    @NotBlank
    @Size(max = 72) // limite de BCrypt
    private String password;

    @NotNull
    private Role role;

    private String email;

    /** Requis uniquement pour un CLIENT, qui possède une fiche client. */
    private String nom;

    @AssertTrue(message = "Le nom est obligatoire pour un compte client")
    public boolean isNomValide() {
        return role != Role.CLIENT || (nom != null && !nom.isBlank());
    }
}
