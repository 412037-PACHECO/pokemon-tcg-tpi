package com.tpi.pokemontcg.game.service;

import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import java.util.List;
import java.util.UUID;

public class GameViewMapper {
    public GameView visibleTo(GameState state, UUID viewerId) {
        PlayerGameState self = state.player(viewerId);
        if (self == null) throw new IllegalArgumentException("Viewer is not a participant");
        PlayerGameState opponent = state.players().values().stream().filter(p -> !p.playerId().equals(viewerId)).findFirst().orElse(null);
        return new GameView(state.id(), state.status(), state.activePlayerId(), state.phase(), view(self, true), view(opponent, false), state.winnerId());
    }
    private GameView.PlayerView view(PlayerGameState p, boolean own) {
        if (p == null) return null;
        List<String> hand = own ? p.hand().stream().map(CardTemplate::id).toList() : List.of();
        String active = p.active() == null ? null : p.active().template().id();
        List<String> bench = p.bench().stream().map(b -> b.template().id()).toList();
        return new GameView.PlayerView(p.playerId(), p.deck().size(), p.hand().size(), hand, p.prizes().size(), active, bench, p.discard().size());
    }
}
