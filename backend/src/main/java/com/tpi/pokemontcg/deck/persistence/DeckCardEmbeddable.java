package com.tpi.pokemontcg.deck.persistence;

import jakarta.persistence.Embeddable;

@Embeddable
public class DeckCardEmbeddable {
    private String cardId;
    private int quantity;
    public DeckCardEmbeddable() {}
    public DeckCardEmbeddable(String cardId, int quantity) { this.cardId = cardId; this.quantity = quantity; }
    public String getCardId() { return cardId; }
    public int getQuantity() { return quantity; }
}
