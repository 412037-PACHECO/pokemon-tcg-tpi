package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.TurnPhase;

public class TurnManager {
    private final SetupManager setupManager = new SetupManager();
    public void initialDraw(GameState state) {
        if (!state.turnFlags().firstTurnOfGame) setupManager.draw(state.player(state.activePlayerId()), 1);
        state.setPhase(TurnPhase.MAIN);
    }
    public void advance(GameState state) {
        switch (state.phase()) {
            case DRAW -> initialDraw(state);
            case MAIN -> state.setPhase(TurnPhase.ATTACK);
            case ATTACK -> state.setPhase(TurnPhase.BETWEEN_TURNS);
            case BETWEEN_TURNS -> startNextTurn(state);
        }
    }
    public void startNextTurn(GameState state) {
        var next = state.opponent(state.activePlayerId()).playerId();
        state.setActivePlayerId(next);
        state.turnFlags().resetForNewTurn();
        state.turnFlags().firstTurnOfGame = false;
        state.players().values().forEach(p -> { if (p.active() != null) p.active().markTurnStarted(); p.bench().forEach(InPlayPokemon::markTurnStarted); });
        state.setPhase(TurnPhase.DRAW);
    }
}
