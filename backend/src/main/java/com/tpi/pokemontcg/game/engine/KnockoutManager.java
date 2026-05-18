package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.game.model.PlayerGameState;

public class KnockoutManager {
    public void resolveActiveKnockout(PlayerGameState knockedOut, PlayerGameState prizeTaker) {
        if (knockedOut.active() == null || !knockedOut.active().isKnockedOut()) return;
        knockedOut.discard().addAll(knockedOut.active().allCardsForDiscard());
        knockedOut.active().attachedCards().forEach(a -> knockedOut.discard().add(a.card()));
        int prizes = knockedOut.active().template().isPokemonEx() ? 2 : 1;
        for (int i = 0; i < prizes && !prizeTaker.prizes().isEmpty(); i++) prizeTaker.hand().add(prizeTaker.prizes().remove(0));
        knockedOut.setActive(knockedOut.bench().isEmpty() ? null : knockedOut.bench().remove(0));
    }
}
