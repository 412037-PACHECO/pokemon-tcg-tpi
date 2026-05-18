package com.tpi.pokemontcg.game.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tpi.pokemontcg.card.CardService;
import com.tpi.pokemontcg.deck.DeckService;
import com.tpi.pokemontcg.game.model.GameStatus;
import com.tpi.pokemontcg.game.repository.GameLogEntryRepository;
import com.tpi.pokemontcg.game.repository.GameRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class GameServicePersistenceTest {
    @Autowired GameService service;
    @Autowired GameRepository repository;
    @Autowired GameLogEntryRepository logRepository;
    @Autowired CardService cardService;
    @Autowired DeckService deckService;

    @Test void createAndJoinPersistGameStateInRepository() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        GameView created = service.create(p1);
        service.join(created.gameId(), p2);

        var entity = repository.findById(created.gameId()).orElseThrow();
        assertThat(entity.getStatus()).isEqualTo(GameStatus.SETUP);
        assertThat(entity.getPlayer1Id()).isEqualTo(p1);
        assertThat(entity.getPlayer2Id()).isEqualTo(p2);
        assertThat(entity.getGameStateJson()).contains(p1.toString(), p2.toString());
    }

    @Test void createWithValidDeckPersistsRealInitialDeck() {
        cardService.sync("xy1");
        UUID p1 = UUID.randomUUID();
        UUID deckId = deckService.create(p1, new DeckService.CreateDeckRequest("Water", List.of(
                new DeckService.CardQuantity("xy1-12", 4),
                new DeckService.CardQuantity("xy1-129", 56)))).getId();

        GameView created = service.create(p1, deckId);

        assertThat(created.self().deckCount()).isEqualTo(60);
        assertThat(repository.findById(created.gameId()).orElseThrow().getGameStateJson()).contains("xy1-12", "xy1-129");
    }

    @Test void createRejectsMissingDeck() {
        assertThatThrownBy(() -> service.create(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(RuntimeException.class);
    }

    @Test void gameLogSurvivesRepositoryReloadAndIsOrdered() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        GameView created = service.create(p1);
        service.join(created.gameId(), p2);

        assertThat(logRepository.findByGame_IdOrderBySequenceNumberAsc(created.gameId()))
                .extracting("actionType")
                .containsExactly("CREATE_GAME", "JOIN_GAME");

        @SuppressWarnings("unchecked")
        List<java.util.Map<String, Object>> entries = (List<java.util.Map<String, Object>>) service.log(created.gameId()).get("entries");
        assertThat(entries).hasSize(2);
        assertThat(entries.get(0).get("actionType")).isEqualTo("CREATE_GAME");
        assertThat(entries.get(1).get("actionType")).isEqualTo("JOIN_GAME");
    }
}
