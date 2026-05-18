package com.tpi.pokemontcg.deck.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "decks")
public class DeckEntity {
    @Id
    private UUID id;
    private UUID playerId;
    private String name;
    private boolean valid;
    private Instant createdAt;
    @ElementCollection
    @CollectionTable(name = "deck_cards", joinColumns = @JoinColumn(name = "deck_id"))
    private List<DeckCardEmbeddable> cards = new ArrayList<>();

    public DeckEntity() {}
    public DeckEntity(UUID id, UUID playerId, String name, boolean valid, List<DeckCardEmbeddable> cards) {
        this.id = id; this.playerId = playerId; this.name = name; this.valid = valid; this.cards = cards; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getPlayerId() { return playerId; }
    public String getName() { return name; }
    public boolean isValid() { return valid; }
    public Instant getCreatedAt() { return createdAt; }
    public List<DeckCardEmbeddable> getCards() { return cards; }
    public void setValid(boolean valid) { this.valid = valid; }
}
