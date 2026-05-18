package com.tpi.pokemontcg.card.model;

import java.util.List;

public record CardTemplate(
        String id,
        String name,
        CardType cardType,
        List<CardSubtype> subtypes,
        Integer hp,
        PokemonStage stage,
        String evolvesFrom,
        List<PokemonType> pokemonTypes,
        TrainerType trainerType,
        EnergyType energyType,
        List<AttackTemplate> attacks,
        List<AbilityTemplate> abilities,
        List<Weakness> weaknesses,
        List<Resistance> resistances,
        int retreatCost,
        boolean aceSpec,
        boolean basicEnergy,
        String imageUrl,
        String setCode) {
    public CardTemplate {
        subtypes = List.copyOf(subtypes == null ? List.of() : subtypes);
        pokemonTypes = List.copyOf(pokemonTypes == null ? List.of() : pokemonTypes);
        attacks = List.copyOf(attacks == null ? List.of() : attacks);
        abilities = List.copyOf(abilities == null ? List.of() : abilities);
        weaknesses = List.copyOf(weaknesses == null ? List.of() : weaknesses);
        resistances = List.copyOf(resistances == null ? List.of() : resistances);
    }

    public boolean isBasicPokemon() { return cardType == CardType.POKEMON && stage == PokemonStage.BASIC; }
    public boolean isPokemonEx() { return subtypes.contains(CardSubtype.EX); }
}
