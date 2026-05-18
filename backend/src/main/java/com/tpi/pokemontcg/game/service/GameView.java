package com.tpi.pokemontcg.game.service;

import com.tpi.pokemontcg.game.model.GameStatus;
import com.tpi.pokemontcg.game.model.TurnPhase;
import java.util.List;
import java.util.UUID;

public record GameView(UUID gameId, GameStatus status, UUID activePlayerId, TurnPhase phase, PlayerView self, PlayerView opponent, UUID winnerId) {
    public record PlayerView(UUID playerId, int deckCount, int handCount, List<String> handCardIds, int prizeCount, String activeCardId, List<String> benchCardIds, int discardCount) {
        public PlayerView withoutPrivateCards() {
            return new PlayerView(playerId, deckCount, handCount, List.of(), prizeCount, activeCardId, benchCardIds, discardCount);
        }
    }

    public GameView publicView() {
        return new GameView(gameId, status, activePlayerId, phase, self.withoutPrivateCards(), opponent.withoutPrivateCards(), winnerId);
    }

    public GameView privateOnly() {
        return this;
    }

    public record PublicGameView(UUID gameId, GameStatus status, UUID activePlayerId, TurnPhase phase,
            PublicPlayerView playerOne, PublicPlayerView playerTwo, UUID winnerId) {}

    public record PublicPlayerView(UUID playerId, int deckCount, int handCount, int prizeCount,
            String activeCardId, List<String> benchCardIds, int discardCount) {}

}
