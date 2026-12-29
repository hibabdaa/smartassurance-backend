package com.smartassurance.dto;

import com.smartassurance.entity.enums.TypeClient;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank
    private String username;

    @NotBlank
    @Size(max = 72) // limite de BCrypt
    private String password;

    @NotBlank
    private String nom;

    private String email;
    private String telephone;
    private TypeClient type; // <-- Nouveau champ (PHYSIQUE ou SOCIETE)
}