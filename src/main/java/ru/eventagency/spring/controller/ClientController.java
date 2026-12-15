package ru.eventagency.spring.controller;

import ru.eventagency.spring.repository.ClientRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clients")
public class ClientController {
    private final ClientRepository clients;

    public ClientController(ClientRepository clients) { this.clients = clients; }

    @GetMapping
    public List<Map<String, Object>> list() {
        return clients.findAll().stream()
                .map(c -> Map.<String, Object>of("id", c.getId(), "name", c.getFullName()))
                .toList();
    }
}
