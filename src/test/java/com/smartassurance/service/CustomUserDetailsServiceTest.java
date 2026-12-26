package com.smartassurance.service;

import com.smartassurance.entity.Utilisateur;
import com.smartassurance.entity.enums.Role;
import com.smartassurance.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UtilisateurRepository userRepository;
    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void loadUserByUsername_mappeRoleEtStatutActif() {
        Utilisateur user = new Utilisateur();
        user.setUsername("admin");
        user.setPassword("pwd");
        user.setRole(Role.ADMIN);
        user.setActif(false);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("admin");

        assertEquals("admin", details.getUsername());
        assertEquals("pwd", details.getPassword());
        assertFalse(details.isEnabled());
        assertTrue(details.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
    }

    @Test
    void loadUserByUsername_inconnu_leveUsernameNotFoundException() {
        when(userRepository.findByUsername("x")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("x"));
    }
}
