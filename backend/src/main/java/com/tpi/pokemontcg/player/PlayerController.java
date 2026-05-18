package com.tpi.pokemontcg.player;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/players")
public class PlayerController {
    private final PlayerRepository repository;
    public PlayerController(PlayerRepository repository) { this.repository = repository; }
    @PostMapping
    public ResponseEntity<Player> create(@RequestBody CreatePlayerRequest request) {
        return ResponseEntity.status(201).body(repository.save(new Player(request.username(), request.displayName())));
    }
    @GetMapping("/{playerId}")
    public Player get(@PathVariable UUID playerId) { return repository.findById(playerId).orElseThrow(); }
    public record CreatePlayerRequest(String username, String displayName) {}
}
