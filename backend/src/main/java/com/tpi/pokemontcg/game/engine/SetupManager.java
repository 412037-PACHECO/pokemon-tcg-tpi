package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import java.util.List;

public class SetupManager {
    public void drawInitialHand(PlayerGameState player) { draw(player, 7); }
    public boolean hasBasicPokemon(PlayerGameState player) { return player.hand().stream().anyMatch(CardTemplate::isBasicPokemon); }
    public void mulligan(PlayerGameState player) {
        player.deck().addAll(player.hand()); player.hand().clear(); player.incrementMulligans(); drawInitialHand(player);
    }
    public void chooseActive(PlayerGameState player, int handIndex) { player.setActive(new InPlayPokemon(player.hand().remove(handIndex))); }
    public void chooseBench(PlayerGameState player, List<Integer> handIndices) {
        handIndices.stream().sorted((a,b) -> b-a).forEach(i -> player.bench().add(new InPlayPokemon(player.hand().remove((int)i))));
    }
    public void setPrizes(PlayerGameState player) { for (int i = 0; i < 6 && !player.deck().isEmpty(); i++) player.prizes().add(player.deck().remove(0)); }
    public void defineFirstPlayer(GameState state, CoinFlipService coin) { state.setActivePlayerId(state.players().keySet().stream().skip(coin.heads() ? 0 : 1).findFirst().orElseThrow()); }
    public void draw(PlayerGameState player, int count) { for (int i = 0; i < count && !player.deck().isEmpty(); i++) player.hand().add(player.deck().remove(0)); }
}
