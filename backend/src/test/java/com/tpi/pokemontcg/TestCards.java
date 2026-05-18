package com.tpi.pokemontcg;

import com.tpi.pokemontcg.card.model.AttackTemplate;
import com.tpi.pokemontcg.card.model.CardSubtype;
import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.model.EnergyCost;
import com.tpi.pokemontcg.card.model.EnergyType;
import com.tpi.pokemontcg.card.model.PokemonStage;
import com.tpi.pokemontcg.card.model.PokemonType;
import com.tpi.pokemontcg.card.model.Resistance;
import com.tpi.pokemontcg.card.model.TrainerType;
import com.tpi.pokemontcg.card.model.Weakness;
import java.util.List;

public final class TestCards {
    private TestCards() {}
    public static CardTemplate basic(String id, String name) {
        return new CardTemplate(id, name, CardType.POKEMON, List.of(CardSubtype.BASIC), 60, PokemonStage.BASIC, null,
                List.of(PokemonType.FIRE), TrainerType.ITEM, null,
                List.of(new AttackTemplate("Hit", new EnergyCost(List.of(PokemonType.FIRE)), 30, "")), List.of(), List.of(), List.of(), 1, false, false, null, "test");
    }
    public static CardTemplate stage1(String id, String name, String evolvesFrom) {
        return new CardTemplate(id, name, CardType.POKEMON, List.of(CardSubtype.STAGE_1), 90, PokemonStage.STAGE_1, evolvesFrom,
                List.of(PokemonType.FIRE), null, null, List.of(), List.of(), List.of(), List.of(), 1, false, false, null, "test");
    }
    public static CardTemplate energy(String id, boolean basic) {
        return new CardTemplate(id, basic ? "Fire Energy" : "Special Energy", CardType.ENERGY, List.of(basic ? CardSubtype.BASIC_ENERGY : CardSubtype.SPECIAL_ENERGY), null, null, null,
                List.of(), null, basic ? EnergyType.BASIC : EnergyType.SPECIAL, List.of(), List.of(), List.of(), List.of(), 0, false, basic, null, "test");
    }
    public static CardTemplate trainer(String id, String name, TrainerType type, boolean ace) {
        return new CardTemplate(id, name, CardType.TRAINER, List.of(ace ? CardSubtype.ACE_SPEC : CardSubtype.ITEM), null, null, null,
                List.of(), type, null, List.of(), List.of(), List.of(), List.of(), 0, ace, false, null, "test");
    }
    public static CardTemplate defenderWithWeakness() {
        return new CardTemplate("d", "Defender", CardType.POKEMON, List.of(CardSubtype.BASIC), 100, PokemonStage.BASIC, null,
                List.of(PokemonType.GRASS), null, null, List.of(), List.of(), List.of(new Weakness(PokemonType.FIRE, 2)), List.of(new Resistance(PokemonType.WATER, 20)), 1, false, false, null, "test");
    }
}
