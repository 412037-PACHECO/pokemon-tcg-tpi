package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import com.tpi.pokemontcg.game.model.TurnPhase;
import java.util.UUID;

public class VictoryConditionChecker {
    public boolean checkPrizeVictory(PlayerGameState player) { return player.prizes().isEmpty(); }
    public boolean checkNoPokemonDefeat(PlayerGameState player) { return player.active() == null && player.bench().isEmpty(); }
    public boolean checkEmptyDeckDefeat(PlayerGameState player, TurnPhase phase) { return phase == TurnPhase.DRAW && player.deck().isEmpty(); }
    public VictoryResult check(GameState state) {
        UUID winner = null; int wins = 0;
        for (PlayerGameState p : state.players().values()) {
            PlayerGameState o = state.opponent(p.playerId());
            if (checkPrizeVictory(p) || checkNoPokemonDefeat(o) || checkEmptyDeckDefeat(o, state.phase())) { winner = p.playerId(); wins++; }
        }
        if (wins > 1) return new VictoryResult(false, null, true, "Sudden death");
        return wins == 1 ? new VictoryResult(true, winner, false, "Victory condition met") : new VictoryResult(false, null, false, "No winner");
    }
}
