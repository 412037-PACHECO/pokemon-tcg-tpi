package com.tpi.pokemontcg.deck;

import com.tpi.pokemontcg.deck.model.Deck;
import com.tpi.pokemontcg.deck.model.DeckCard;
import java.util.ArrayList;

public class DeckValidator {
    public DeckValidationResult validate(Deck deck) {
        var errors = new ArrayList<String>();
        if (deck.cardCount() != 60) errors.add("Deck must contain exactly 60 cards");
        for (DeckCard entry : deck.cards()) {
            if (!entry.card().basicEnergy() && entry.quantity() > 4) {
                errors.add("Deck has more than 4 copies of " + entry.card().name());
            }
        }
        int aceSpec = deck.cards().stream().filter(c -> c.card().aceSpec()).mapToInt(DeckCard::quantity).sum();
        if (aceSpec > 1) errors.add("Deck can contain at most 1 ACE SPEC card");
        boolean hasBasic = deck.cards().stream().anyMatch(c -> c.card().isBasicPokemon() && c.quantity() > 0);
        if (!hasBasic) errors.add("Deck must contain at least 1 Basic Pokemon");
        return errors.isEmpty() ? DeckValidationResult.success() : DeckValidationResult.invalid(errors);
    }
}
