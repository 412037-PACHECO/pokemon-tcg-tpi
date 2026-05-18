package com.tpi.pokemontcg.deck;

import com.tpi.pokemontcg.card.CardService;
import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.deck.model.Deck;
import com.tpi.pokemontcg.deck.model.DeckCard;
import com.tpi.pokemontcg.deck.persistence.DeckCardEmbeddable;
import com.tpi.pokemontcg.deck.persistence.DeckEntity;
import com.tpi.pokemontcg.deck.persistence.DeckRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DeckService {
    private final DeckRepository repository;
    private final CardService cardService;
    private final DeckValidator validator = new DeckValidator();

    public DeckService(DeckRepository repository, CardService cardService) { this.repository = repository; this.cardService = cardService; }

    public DeckEntity create(UUID playerId, CreateDeckRequest request) {
        var cards = request.cards().stream().map(c -> new DeckCardEmbeddable(c.cardId(), c.quantity())).toList();
        var entity = new DeckEntity(UUID.randomUUID(), playerId, request.name(), false, cards);
        entity.setValid(validate(toDomain(entity)).valid());
        return repository.save(entity);
    }
    public DeckEntity get(UUID deckId) { return repository.findById(deckId).orElseThrow(); }
    public DeckEntity getForPlayer(UUID playerId, UUID deckId) {
        DeckEntity deck = get(deckId);
        if (!deck.getPlayerId().equals(playerId)) throw new IllegalArgumentException("Deck does not belong to player");
        return deck;
    }
    public List<DeckEntity> list(UUID playerId) { return repository.findByPlayerId(playerId); }
    public SimpleValidationResponse validate(UUID deckId) {
        return validate(toDomain(get(deckId)));
    }
    public SimpleValidationResponse validateForPlayer(UUID playerId, UUID deckId) { getForPlayer(playerId, deckId); return validate(deckId); }

    public List<CardTemplate> requirePlayableDeck(UUID playerId, UUID deckId) {
        DeckEntity deck = getForPlayer(playerId, deckId);
        var validation = validate(toDomain(deck));
        if (!validation.valid()) throw new IllegalArgumentException("Deck invalid: " + String.join("; ", validation.errors()));
        return expand(deck);
    }

    private SimpleValidationResponse validate(Deck deck) {
        var result = validator.validate(deck);
        return new SimpleValidationResponse(result.valid(), result.errors());
    }

    private Deck toDomain(DeckEntity entity) {
        return new Deck(entity.getId(), entity.getPlayerId(), entity.getName(), entity.getCards().stream()
                .map(c -> new DeckCard(cardService.template(c.getCardId()), c.getQuantity()))
                .toList());
    }

    private List<CardTemplate> expand(DeckEntity deck) {
        var expanded = new ArrayList<CardTemplate>();
        for (DeckCardEmbeddable card : deck.getCards()) {
            CardTemplate template = cardService.template(card.getCardId());
            for (int i = 0; i < card.getQuantity(); i++) expanded.add(template);
        }
        return expanded;
    }

    public record CreateDeckRequest(String name, List<CardQuantity> cards) {}
    public record CardQuantity(String cardId, int quantity) {}
    public record SimpleValidationResponse(boolean valid, List<String> errors) {}
}
