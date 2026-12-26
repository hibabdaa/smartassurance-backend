package com.smartassurance.config;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.repository.ClientRepository;
import com.smartassurance.repository.UtilisateurRepository;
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
                                   PasswordEncoder passwordEncoder) {
        return args -> {
            // Création de l'Admin si inexistant
            if (userRepository.findByUsername("admin").isEmpty()) {
                Utilisateur admin = new Utilisateur();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setEmail("admin@smartassurance.ma");
                admin.setRole(Role.ADMIN);
                admin.setActif(true);
                userRepository.save(admin);
                System.out.println("✅ Compte Admin créé (admin / admin123)");
            }

            // Création du Gestionnaire si inexistant
            if (userRepository.findByUsername("gestionnaire").isEmpty()) {
                Utilisateur gestion = new Utilisateur();
                gestion.setUsername("gestionnaire");
                gestion.setPassword(passwordEncoder.encode("gestion123"));
                gestion.setEmail("gestion@smartassurance.ma");
                gestion.setRole(Role.GESTIONNAIRE);
                gestion.setActif(true);
                userRepository.save(gestion);
                System.out.println("✅ Compte Gestionnaire créé (gestionnaire / gestion123)");
            }

            // Création du Client si inexistant
            if (userRepository.findByUsername("client").isEmpty()) {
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
                clientUser.setPassword(passwordEncoder.encode("client123"));
                clientUser.setEmail("client@smartassurance.ma");
                clientUser.setRole(Role.CLIENT);
                clientUser.setClient(client);
                clientUser.setActif(true);
                userRepository.save(clientUser);
                System.out.println("✅ Compte Client créé (client / client123)");
            }
        };
    }
}