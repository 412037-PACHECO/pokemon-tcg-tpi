package com.tpi.pokemontcg.game.model;

import com.tpi.pokemontcg.card.model.CardTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerGameState {
    private final UUID playerId;
    private final List<CardTemplate> deck = new ArrayList<>();
    private final List<CardTemplate> hand = new ArrayList<>();
    private final List<CardTemplate> prizes = new ArrayList<>();
    private final List<CardTemplate> discard = new ArrayList<>();
    private final List<InPlayPokemon> bench = new ArrayList<>();
    private InPlayPokemon active;
    private int mulligans;
    public PlayerGameState(UUID playerId, List<CardTemplate> deck) { this.playerId = playerId; this.deck.addAll(deck); }
    public UUID playerId() { return playerId; }
    public List<CardTemplate> deck() { return deck; }
    public List<CardTemplate> hand() { return hand; }
    public List<CardTemplate> prizes() { return prizes; }
    public List<CardTemplate> discard() { return discard; }
    public List<InPlayPokemon> bench() { return bench; }
    public InPlayPokemon active() { return active; }
    public void setActive(InPlayPokemon active) { this.active = active; }
    public int mulligans() { return mulligans; }
    public void incrementMulligans() { mulligans++; }
}
