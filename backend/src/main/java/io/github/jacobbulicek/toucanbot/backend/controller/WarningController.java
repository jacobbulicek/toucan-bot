package io.github.jacobbulicek.toucanbot.backend.controller;

import io.github.jacobbulicek.toucanbot.backend.model.CreateWarningRequest;
import io.github.jacobbulicek.toucanbot.backend.model.WarningResponse;
import io.github.jacobbulicek.toucanbot.backend.service.WarningService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users/{discordId}/warnings")
public class WarningController {

    private final WarningService service;

    public WarningController(WarningService service) {
        this.service = service;
    }

    @GetMapping
    public List<WarningResponse> list(@PathVariable String discordId) {
        return service.listForUser(discordId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WarningResponse create(
            @PathVariable String discordId,
            @Valid @RequestBody CreateWarningRequest request
    ) {
        return service.create(discordId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable String discordId,
            @PathVariable Long id
    ) {
        boolean removed = service.delete(discordId, id);
        if (removed) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
