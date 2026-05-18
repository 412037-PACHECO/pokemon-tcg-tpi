package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.card.model.CardTemplate;
import java.util.ArrayList;
import java.util.List;

public class DeckShuffler {
    private final RandomProvider random;
    public DeckShuffler(RandomProvider random) { this.random = random; }
    public List<CardTemplate> shuffle(List<CardTemplate> cards) {
        var copy = new ArrayList<>(cards);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            var tmp = copy.get(i); copy.set(i, copy.get(j)); copy.set(j, tmp);
        }
        return copy;
    }
}
