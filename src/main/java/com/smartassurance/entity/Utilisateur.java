package com.smartassurance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.smartassurance.entity.enums.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "utilisateur")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne
    @JoinColumn(name = "client_id")
    private Client client;
    @Column(nullable = false, unique = true)
    private String username;

    @JsonIgnore // jamais renvoyé par l'API, même haché
    @Column(nullable = false)
    private String password;

    private String email;

    private boolean actif = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
}