package com.smartassurance.service;

import com.smartassurance.entity.Client;
import com.smartassurance.entity.DemandeRemboursement;
import com.smartassurance.entity.enums.TypeRemboursement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class FraudAgentServiceTest {

    private ChatClient.ChatClientRequestSpec requete;
    private FraudAgentService service;
    private DemandeRemboursement demande;

    @BeforeEach
    void setUp() {
        ChatClient chatClient = mock(ChatClient.class);
        requete = mock(ChatClient.ChatClientRequestSpec.class, RETURNS_DEEP_STUBS);
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requete);
        when(requete.user(anyString())).thenReturn(requete);
        service = new FraudAgentService(builder);

        Client client = new Client();
        client.setNom("Sara");
        demande = new DemandeRemboursement();
        demande.setClient(client);
        demande.setMontant(new BigDecimal("500"));
        demande.setType(TypeRemboursement.SANTE);
    }

    private String promptEnvoye() {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(requete).user(captor.capture());
        return captor.getValue();
    }

    @Test
    void analyserDemande_transmetLesDetailsEtRetourneLAvis() {
        demande.setDescription("Consultation cardiologue");
        when(requete.call().content()).thenReturn("Risque faible");

        assertEquals("Risque faible", service.analyserDemande(demande, "- Aucun doublon"));

        String prompt = promptEnvoye();
        assertTrue(prompt.contains("Sara"));
        assertTrue(prompt.contains("500"));
        assertTrue(prompt.contains("Consultation cardiologue"));
        assertTrue(prompt.contains("- Aucun doublon"));
    }

    @Test
    void analyserDemande_descriptionVide_leSignaleDansLePrompt() {
        demande.setDescription("");

        service.analyserDemande(demande, "");

        assertTrue(promptEnvoye().contains("Aucune description fournie"));
    }

    @Test
    void analyserDemande_iaIndisponible_retourneUnMessageDeRepli() {
        when(requete.call()).thenThrow(new RuntimeException("connexion refusée"));

        assertEquals("Compte-rendu IA indisponible pour le moment.", service.analyserDemande(demande, ""));
    }
}
