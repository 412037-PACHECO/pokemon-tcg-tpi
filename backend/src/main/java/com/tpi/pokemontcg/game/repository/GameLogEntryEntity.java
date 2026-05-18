package com.tpi.pokemontcg.game.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "game_log_entries")
public class GameLogEntryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private GameEntity game;
    @Column(name = "turn_number", nullable = false)
    private int turnNumber;
    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;
    @Column(name = "player_id")
    private UUID playerId;
    @Column(name = "action_type", nullable = false)
    private String actionType;
    @Column(nullable = false)
    private String description;
    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public GameLogEntryEntity() {}

    public GameLogEntryEntity(GameEntity game, int turnNumber, long sequenceNumber, UUID playerId, String actionType, String description, String payloadJson) {
        this.game = game;
        this.turnNumber = turnNumber;
        this.sequenceNumber = sequenceNumber;
        this.playerId = playerId;
        this.actionType = actionType;
        this.description = description;
        this.payloadJson = payloadJson;
    }

    public Long getId() { return id; }
    public GameEntity getGame() { return game; }
    public int getTurnNumber() { return turnNumber; }
    public long getSequenceNumber() { return sequenceNumber; }
    public UUID getPlayerId() { return playerId; }
    public String getActionType() { return actionType; }
    public String getDescription() { return description; }
    public String getPayloadJson() { return payloadJson; }
    public Instant getCreatedAt() { return createdAt; }
}
