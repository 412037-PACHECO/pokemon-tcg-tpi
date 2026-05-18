package com.tpi.pokemontcg.card.model;

import java.util.List;

public record EnergyCost(List<PokemonType> types) {
    public EnergyCost { types = List.copyOf(types); }
    public int size() { return types.size(); }
}
