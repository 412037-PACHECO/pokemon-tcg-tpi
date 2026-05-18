package com.tpi.pokemontcg.card.pokemontcgio;

import com.tpi.pokemontcg.card.model.CardTemplate;
import java.util.List;

public interface PokemonTcgApiClient {
    List<CardTemplate> fetchSet(String setCode);
}
