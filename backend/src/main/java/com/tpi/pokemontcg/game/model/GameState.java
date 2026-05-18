package com.tpi.pokemontcg.game.model;

import com.tpi.pokemontcg.card.model.CardTemplate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class GameState {
    private final UUID id;
    private final Map<UUID, PlayerGameState> players = new LinkedHashMap<>();
    private GameStatus status = GameStatus.WAITING_FOR_PLAYER;
    private UUID activePlayerId;
    private TurnPhase phase = TurnPhase.DRAW;
    private final TurnFlags turnFlags = new TurnFlags();
    private CardTemplate stadium;
    private UUID winnerId;
    public GameState(UUID id) { this.id = id; }
    public UUID id() { return id; }
    public Map<UUID, PlayerGameState> players() { return players; }
    public GameStatus status() { return status; }
    public void setStatus(GameStatus status) { this.status = status; }
    public UUID activePlayerId() { return activePlayerId; }
    public void setActivePlayerId(UUID id) { this.activePlayerId = id; }
    public TurnPhase phase() { return phase; }
    public void setPhase(TurnPhase phase) { this.phase = phase; }
    public TurnFlags turnFlags() { return turnFlags; }
    public CardTemplate stadium() { return stadium; }
    public void setStadium(CardTemplate stadium) { this.stadium = stadium; }
    public UUID winnerId() { return winnerId; }
    public void setWinnerId(UUID winnerId) { this.winnerId = winnerId; }
    public PlayerGameState player(UUID id) { return players.get(id); }
    public PlayerGameState opponent(UUID id) { return players.values().stream().filter(p -> !p.playerId().equals(id)).findFirst().orElseThrow(); }
}
