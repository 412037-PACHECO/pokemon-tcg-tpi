package com.tpi.pokemontcg.game.model;

import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.PokemonType;

public record AttachedCard(CardTemplate card, PokemonType providesType) {}
