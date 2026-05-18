package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import com.tpi.pokemontcg.game.model.SpecialCondition;

public class StatusEffectManager {
    private final CoinFlipService coinFlipService;
    public StatusEffectManager(CoinFlipService coinFlipService) { this.coinFlipService = coinFlipService; }
    public void applyCondition(InPlayPokemon pokemon, SpecialCondition condition) {
        if (condition == SpecialCondition.ASLEEP || condition == SpecialCondition.CONFUSED || condition == SpecialCondition.PARALYZED) {
            pokemon.conditions().remove(SpecialCondition.ASLEEP);
            pokemon.conditions().remove(SpecialCondition.CONFUSED);
            pokemon.conditions().remove(SpecialCondition.PARALYZED);
        }
        pokemon.conditions().add(condition);
    }
    public void processBetweenTurns(PlayerGameState player) {
        process(player.active());
        player.bench().forEach(this::process);
    }
    private void process(InPlayPokemon p) {
        if (p == null) return;
        if (p.conditions().contains(SpecialCondition.POISONED)) p.addDamage(10);
        if (p.conditions().contains(SpecialCondition.BURNED) && !coinFlipService.heads()) p.addDamage(20);
        if (p.conditions().contains(SpecialCondition.ASLEEP) && coinFlipService.heads()) p.conditions().remove(SpecialCondition.ASLEEP);
        p.conditions().remove(SpecialCondition.PARALYZED);
    }
    public void clearConditionsOnRetreat(InPlayPokemon pokemon) { pokemon.conditions().clear(); }
    public void clearConditionsOnEvolve(InPlayPokemon pokemon) { pokemon.conditions().clear(); }
    public boolean resolveConfusion(InPlayPokemon pokemon) { boolean heads = coinFlipService.heads(); if (!heads) pokemon.addDamage(30); return heads; }
}
