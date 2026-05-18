package com.tpi.pokemontcg.game.engine.attack;

import com.tpi.pokemontcg.card.model.PokemonType;
import com.tpi.pokemontcg.card.model.Resistance;
import com.tpi.pokemontcg.card.model.Weakness;
import java.util.List;

public record DamageCalculationContext(int baseDamage, PokemonType attackerType, List<Weakness> weaknesses, List<Resistance> resistances, int attackerModifier, int defenderModifier) {}
