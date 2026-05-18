package com.tpi.pokemontcg.game.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpi.pokemontcg.TestCards;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GameViewMapperTest {
    @Test void rivalViewDoesNotContainOpponentHandDeckOrderOrPrizeContent() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        GameState state = new GameState(UUID.randomUUID());
        PlayerGameState one = new PlayerGameState(p1, List.of(TestCards.basic("deck-1", "Deck One"), TestCards.basic("deck-2", "Deck Two")));
        one.hand().add(TestCards.basic("secret-hand", "Secret Hand"));
        one.prizes().add(TestCards.basic("secret-prize", "Secret Prize"));
        PlayerGameState two = new PlayerGameState(p2, List.of(TestCards.basic("rival-deck", "Rival Deck")));
        two.hand().add(TestCards.basic("own-hand", "Own Hand"));
        state.players().put(p1, one);
        state.players().put(p2, two);

        GameView viewForTwo = new GameViewMapper().visibleTo(state, p2);

        assertThat(viewForTwo.self().handCardIds()).containsExactly("own-hand");
        assertThat(viewForTwo.opponent().handCardIds()).isEmpty();
        assertThat(viewForTwo.opponent().handCount()).isEqualTo(1);
        assertThat(viewForTwo.opponent().deckCount()).isEqualTo(2);
        assertThat(viewForTwo.opponent().prizeCount()).isEqualTo(1);
        assertThat(viewForTwo.toString()).doesNotContain("secret-hand", "deck-1", "deck-2", "secret-prize");
    }
}
