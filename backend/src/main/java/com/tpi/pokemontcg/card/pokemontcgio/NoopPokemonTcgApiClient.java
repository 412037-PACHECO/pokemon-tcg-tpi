package com.tpi.pokemontcg.card.pokemontcgio;

import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.*;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class NoopPokemonTcgApiClient implements PokemonTcgApiClient {
    @Override
    public List<CardTemplate> fetchSet(String setCode) {
        String set = setCode == null || setCode.isBlank() ? "xy1" : setCode;
        // Local seed fallback for the card cache. This adapter is only used by explicit sync, never during active matches.
        return List.of(
                new CardTemplate("xy1-12", "Froakie", CardType.POKEMON, List.of(CardSubtype.BASIC), 60, PokemonStage.BASIC, null,
                        List.of(PokemonType.WATER), null, null,
                        List.of(new AttackTemplate("Pound", new EnergyCost(List.of(PokemonType.COLORLESS)), 10, "")),
                        List.of(), List.of(new Weakness(PokemonType.GRASS, 2)), List.of(), 1, false, false, null, set),
                new CardTemplate("xy1-25", "Pikachu", CardType.POKEMON, List.of(CardSubtype.BASIC), 60, PokemonStage.BASIC, null,
                        List.of(PokemonType.LIGHTNING), null, null,
                        List.of(new AttackTemplate("Gnaw", new EnergyCost(List.of(PokemonType.LIGHTNING)), 20, "")),
                        List.of(), List.of(new Weakness(PokemonType.FIGHTING, 2)), List.of(), 1, false, false, null, set),
                new CardTemplate("xy1-129", "Water Energy", CardType.ENERGY, List.of(CardSubtype.BASIC_ENERGY), null, null, null,
                        List.of(PokemonType.WATER), null, EnergyType.BASIC, List.of(), List.of(), List.of(), List.of(), 0, false, true, null, set),
                new CardTemplate("xy1-130", "Lightning Energy", CardType.ENERGY, List.of(CardSubtype.BASIC_ENERGY), null, null, null,
                        List.of(PokemonType.LIGHTNING), null, EnergyType.BASIC, List.of(), List.of(), List.of(), List.of(), 0, false, true, null, set),
                new CardTemplate("xy1-140", "Potion", CardType.TRAINER, List.of(CardSubtype.ITEM), null, null, null,
                        List.of(), TrainerType.ITEM, null, List.of(), List.of(), List.of(), List.of(), 0, false, false, null, set));
    }
}
