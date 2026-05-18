package com.tpi.pokemontcg.deck;

import com.tpi.pokemontcg.deck.persistence.DeckEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DeckController {
    private final DeckService service;
    public DeckController(DeckService service) { this.service = service; }
    @PostMapping("/players/{playerId}/decks")
    public ResponseEntity<DeckEntity> create(@PathVariable UUID playerId, @RequestBody DeckService.CreateDeckRequest request) {
        return ResponseEntity.status(201).body(service.create(playerId, request));
    }
    @GetMapping("/players/{playerId}/decks")
    public List<DeckEntity> list(@PathVariable UUID playerId) { return service.list(playerId); }
    @GetMapping("/players/{playerId}/decks/{deckId}")
    public DeckEntity get(@PathVariable UUID playerId, @PathVariable UUID deckId) { return service.getForPlayer(playerId, deckId); }
    @PostMapping("/players/{playerId}/decks/{deckId}/validate")
    public DeckService.SimpleValidationResponse validate(@PathVariable UUID playerId, @PathVariable UUID deckId) { return service.validateForPlayer(playerId, deckId); }
    @GetMapping("/decks/{deckId}")
    public DeckEntity legacyGet(@PathVariable UUID deckId) { return service.get(deckId); }
    @PostMapping("/decks/{deckId}/validate")
    public DeckService.SimpleValidationResponse legacyValidate(@PathVariable UUID deckId) { return service.validate(deckId); }
}
