package com.smartassurance.dto;

import com.smartassurance.entity.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;

/** Compte utilisateur, sans son mot de passe. */
@Data
@AllArgsConstructor
public class UtilisateurResponse {
    private Long id;
    private String username;
    private String email;
    private Role role;
    private boolean actif;
}
