package com.tpi.pokemontcg.game.repository;

import com.tpi.pokemontcg.game.model.GameStatus;
import com.tpi.pokemontcg.game.model.TurnPhase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "games")
public class GameEntity {
    @Id
    private UUID id;
    @Column(name = "player1_id")
    private UUID player1Id;
    @Column(name = "player2_id")
    private UUID player2Id;
    @Column(name = "player1_deck_id")
    private UUID player1DeckId;
    @Column(name = "player2_deck_id")
    private UUID player2DeckId;
    @Enumerated(EnumType.STRING)
    private GameStatus status;
    @Column(name = "current_turn_player_id")
    private UUID currentTurnPlayerId;
    @Enumerated(EnumType.STRING)
    @Column(name = "current_phase")
    private TurnPhase currentPhase;
    @Column(name = "turn_number")
    private int turnNumber;
    @Column(name = "winner_id")
    private UUID winnerId;
    @Lob
    @Column(columnDefinition = "TEXT")
    private String gameStateJson;
    private Instant createdAt;
    private Instant updatedAt;

    public GameEntity() {}

    public GameEntity(UUID id, UUID player1Id, UUID player1DeckId, GameStatus status, TurnPhase currentPhase, String gameStateJson) {
        this.id = id;
        this.player1Id = player1Id;
        this.player1DeckId = player1DeckId;
        this.status = status;
        this.currentPhase = currentPhase;
        this.gameStateJson = gameStateJson;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getPlayer1Id() { return player1Id; }
    public UUID getPlayer2Id() { return player2Id; }
    public UUID getPlayer1DeckId() { return player1DeckId; }
    public UUID getPlayer2DeckId() { return player2DeckId; }
    public GameStatus getStatus() { return status; }
    public UUID getCurrentTurnPlayerId() { return currentTurnPlayerId; }
    public TurnPhase getCurrentPhase() { return currentPhase; }
    public int getTurnNumber() { return turnNumber; }
    public UUID getWinnerId() { return winnerId; }
    public String getGameStateJson() { return gameStateJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setPlayer2Id(UUID player2Id) { this.player2Id = player2Id; }
    public void setPlayer1DeckId(UUID player1DeckId) { this.player1DeckId = player1DeckId; }
    public void setPlayer2DeckId(UUID player2DeckId) { this.player2DeckId = player2DeckId; }
    public void setStatus(GameStatus status) { this.status = status; }
    public void setCurrentTurnPlayerId(UUID currentTurnPlayerId) { this.currentTurnPlayerId = currentTurnPlayerId; }
    public void setCurrentPhase(TurnPhase currentPhase) { this.currentPhase = currentPhase; }
    public void setTurnNumber(int turnNumber) { this.turnNumber = turnNumber; }
    public void setWinnerId(UUID winnerId) { this.winnerId = winnerId; }
    public void setGameStateJson(String gameStateJson) { this.gameStateJson = gameStateJson; }
    public void touch() { this.updatedAt = Instant.now(); }
}
