package com.tpi.pokemontcg.player;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "players")
public class Player {
    @Id
    private UUID id;
    private String username;
    private String displayName;
    private Instant createdAt;
    public Player() {}
    public Player(String username, String displayName) { this.id = UUID.randomUUID(); this.username = username; this.displayName = displayName; this.createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public Instant getCreatedAt() { return createdAt; }
}
