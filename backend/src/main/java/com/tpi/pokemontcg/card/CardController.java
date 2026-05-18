package com.tpi.pokemontcg.card;

import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.persistence.CachedCardEntity;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cards")
public class CardController {
    private final CardService service;
    public CardController(CardService service) { this.service = service; }

    @GetMapping
    public CardsResponse list(@RequestParam(required = false) String name,
            @RequestParam(required = false) CardType supertype) {
        List<CachedCardEntity> cards = service.search(name, supertype);
        return new CardsResponse(cards, cards.size(), 0, cards.size());
    }

    @GetMapping("/{cardId}")
    public CachedCardEntity get(@PathVariable String cardId) { return service.get(cardId); }

    @PostMapping("/sync")
    public ResponseEntity<CardService.SyncResult> sync(@RequestParam(defaultValue = "xy1") String setCode) {
        return ResponseEntity.accepted().body(service.sync(setCode));
    }

    public record CardsResponse(List<CachedCardEntity> cards, long totalCount, int page, int size) {}
}
