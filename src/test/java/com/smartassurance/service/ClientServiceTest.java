package com.smartassurance.service;

import com.smartassurance.dto.ClientDto;
import com.smartassurance.entity.Client;
import com.smartassurance.entity.enums.TypeClient;
import com.smartassurance.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;
    @InjectMocks
    private ClientService clientService;

    @Test
    void findAll_retourneLesClients() {
        Client client = new Client();
        when(clientRepository.findAll()).thenReturn(List.of(client));

        assertEquals(List.of(client), clientService.findAll());
    }

    @Test
    void save_mappeLeDtoVersLEntite() {
        ClientDto dto = new ClientDto();
        dto.setNom("ACME");
        dto.setType(TypeClient.SOCIETE);
        dto.setEmail("contact@acme.ma");
        dto.setTelephone("0522000000");

        clientService.save(dto);

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(captor.capture());
        Client client = captor.getValue();
        assertEquals("ACME", client.getNom());
        assertEquals(TypeClient.SOCIETE, client.getType());
        assertEquals("contact@acme.ma", client.getEmail());
        assertEquals("0522000000", client.getTelephone());
        assertNotNull(client.getDateCreation());
    }
}
