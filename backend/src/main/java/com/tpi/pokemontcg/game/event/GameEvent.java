package com.tpi.pokemontcg.game.event;

import java.time.Instant;
import java.util.UUID;

public record GameEvent(UUID gameId, String type, String message, Instant occurredAt) {
    public static GameEvent of(UUID gameId, String type, String message) { return new GameEvent(gameId, type, message, Instant.now()); }
}
