package com.smartassurance.config;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.UtilisateurRepository;
import com.smartassurance.service.UtilisateurService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(UtilisateurRepository userRepository,
                                   ClientRepository clientRepository,
                                   PasswordEncoder passwordEncoder,
                                   UtilisateurService utilisateurService,
                                   @Value("${app.demo.admin-password:}") String adminPassword,
                                   @Value("${app.demo.gestionnaire-password:}") String gestionnairePassword,
                                   @Value("${app.demo.client-password:}") String clientPassword) {
        return args -> {
            // Comptes antérieurs à BCrypt : sans cette reprise, ils ne pourraient plus se connecter
            utilisateurService.hacherMotsDePasseEnClair();

            // Création de l'Admin si inexistant
            if (!adminPassword.isBlank() && userRepository.findByUsername("admin").isEmpty()) {
                Utilisateur admin = new Utilisateur();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setEmail("admin@smartassurance.ma");
                admin.setRole(Role.ADMIN);
                admin.setActif(true);
                userRepository.save(admin);
                System.out.println("✅ Compte Admin créé");
            }

            // Création du Gestionnaire si inexistant
            if (!gestionnairePassword.isBlank() && userRepository.findByUsername("gestionnaire").isEmpty()) {
                Utilisateur gestion = new Utilisateur();
                gestion.setUsername("gestionnaire");
                gestion.setPassword(passwordEncoder.encode(gestionnairePassword));
                gestion.setEmail("gestion@smartassurance.ma");
                gestion.setRole(Role.GESTIONNAIRE);
                gestion.setActif(true);
                userRepository.save(gestion);
                System.out.println("✅ Compte Gestionnaire créé");
            }

            // Création du Client si inexistant
            if (!clientPassword.isBlank() && userRepository.findByUsername("client").isEmpty()) {
                Client client = clientRepository.findByNom("Mohamed Alami").orElseGet(() -> {
                    Client c = new Client();
                    c.setNom("Mohamed Alami");
                    c.setEmail("m.alami@mail.com");
                    c.setTelephone("0600000001");
                    c.setType(TypeClient.PHYSIQUE);
                    c.setDateCreation(LocalDate.now());
                    return clientRepository.save(c);
                });

                Utilisateur clientUser = new Utilisateur();
                clientUser.setUsername("client");
                clientUser.setPassword(passwordEncoder.encode(clientPassword));
                clientUser.setEmail("client@smartassurance.ma");
                clientUser.setRole(Role.CLIENT);
                clientUser.setClient(client);
                clientUser.setActif(true);
                userRepository.save(clientUser);
                System.out.println("✅ Compte Client créé");
            }
        };
    }
}