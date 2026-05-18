package com.tpi.pokemontcg.game.api;

import com.tpi.pokemontcg.game.service.GameActionRequest;
import com.tpi.pokemontcg.game.service.GameService;
import com.tpi.pokemontcg.game.service.GameView;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/games")
public class GameController {
    private final GameService service;
    public GameController(GameService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<GameView> create(@RequestBody CreateOrJoinGameRequest request) { return ResponseEntity.status(201).body(service.create(request.playerId(), request.deckId())); }
    @PostMapping("/{gameId}/join")
    public GameView join(@PathVariable UUID gameId, @RequestBody CreateOrJoinGameRequest request) { return service.join(gameId, request.playerId(), request.deckId()); }
    @GetMapping("/{gameId}/state")
    public GameView get(@PathVariable UUID gameId, @RequestParam UUID viewerId) { return service.view(gameId, viewerId); }
    @GetMapping("/{gameId}")
    public GameView legacyGet(@PathVariable UUID gameId, @RequestParam UUID viewerId) { return service.view(gameId, viewerId); }
    @GetMapping("/{gameId}/log")
    public java.util.Map<String, Object> log(@PathVariable UUID gameId) { return service.log(gameId); }
    @PostMapping("/{gameId}/actions")
    public GameView action(@PathVariable UUID gameId, @RequestBody GameActionRequest request) { return service.action(gameId, request); }
    public record CreateOrJoinGameRequest(UUID playerId, UUID deckId) {}
}
