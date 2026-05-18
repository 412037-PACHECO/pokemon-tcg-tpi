package com.tpi.pokemontcg.deck;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpi.pokemontcg.TestCards;
import com.tpi.pokemontcg.deck.model.Deck;
import com.tpi.pokemontcg.deck.model.DeckCard;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeckValidatorTest {
    private final DeckValidator validator = new DeckValidator();
    @Test void acceptsSixtyCardsWithBasicPokemonAndBasicEnergyException() {
        var deck = new Deck(UUID.randomUUID(), UUID.randomUUID(), "ok", List.of(new DeckCard(TestCards.basic("p", "Charmander"), 4), new DeckCard(TestCards.energy("e", true), 56)));
        assertThat(validator.validate(deck).valid()).isTrue();
    }
    @Test void rejectsWrongSizeMoreThanFourAceSpecAndNoBasicPokemon() {
        var deck = new Deck(UUID.randomUUID(), UUID.randomUUID(), "bad", List.of(new DeckCard(TestCards.trainer("a", "Computer Search", com.tpi.pokemontcg.card.model.TrainerType.ITEM, true), 2), new DeckCard(TestCards.trainer("t", "Potion", com.tpi.pokemontcg.card.model.TrainerType.ITEM, false), 5)));
        assertThat(validator.validate(deck).errors()).hasSizeGreaterThanOrEqualTo(4);
    }
}
