package com.smartassurance.api.controller;

import com.smartassurance.dto.FactureRequest;
import com.smartassurance.dto.FactureResponse;
import com.smartassurance.service.FactureService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/factures")
public class FactureApiController {

    private final FactureService factureService;

    public FactureApiController(FactureService factureService) {
        this.factureService = factureService;
    }

    @PostMapping
    public ResponseEntity<FactureResponse> create(@Valid @RequestBody FactureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(factureService.create(request));
    }

    @GetMapping
    public List<FactureResponse> findAll() {
        return factureService.findAll();
    }

    @GetMapping("/{id}")
    public FactureResponse findById(@PathVariable Long id) {
        return factureService.findById(id);
    }

    @PatchMapping("/{id}/emettre")
    public FactureResponse emettre(@PathVariable Long id) {
        return factureService.emettre(id);
    }

    @PatchMapping("/{id}/payer")
    public FactureResponse payer(@PathVariable Long id) {
        return factureService.payer(id);
    }

    @PatchMapping("/{id}/annuler")
    public FactureResponse annuler(@PathVariable Long id) {
        return factureService.annuler(id);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleTransitionInvalide(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
