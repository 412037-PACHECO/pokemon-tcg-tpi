package com.tpi.pokemontcg.deck.model;

import java.util.List;
import java.util.UUID;

public record Deck(UUID id, UUID playerId, String name, List<DeckCard> cards) {
    public Deck { cards = List.copyOf(cards == null ? List.of() : cards); }
    public int cardCount() { return cards.stream().mapToInt(DeckCard::quantity).sum(); }
}
