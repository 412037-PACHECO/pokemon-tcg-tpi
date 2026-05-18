package com.tpi.pokemontcg.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpi.pokemontcg.TestCards;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.AttachedCard;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import com.tpi.pokemontcg.game.model.SpecialCondition;
import com.tpi.pokemontcg.game.model.TurnPhase;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatusVictoryTurnSetupTest {
    @Test void statusExclusivityAndBetweenTurnsDamage() {
        var p = new InPlayPokemon(TestCards.basic("p", "Pika")); var ps = new PlayerGameState(UUID.randomUUID(), List.of()); ps.setActive(p);
        var manager = new StatusEffectManager(new CoinFlipService(new FixedRandom(true)));
        manager.applyCondition(p, SpecialCondition.ASLEEP); manager.applyCondition(p, SpecialCondition.CONFUSED); manager.applyCondition(p, SpecialCondition.BURNED); manager.applyCondition(p, SpecialCondition.POISONED);
        assertThat(p.conditions()).contains(SpecialCondition.CONFUSED, SpecialCondition.BURNED, SpecialCondition.POISONED).doesNotContain(SpecialCondition.ASLEEP);
        manager.processBetweenTurns(ps);
        assertThat(p.damage()).isEqualTo(10);
    }
    @Test void burnTailsAddsTwoCountersAndPoisonCoexists() {
        var p = new InPlayPokemon(TestCards.basic("p", "Pika")); var ps = new PlayerGameState(UUID.randomUUID(), List.of()); ps.setActive(p);
        var manager = new StatusEffectManager(new CoinFlipService(new FixedRandom(false)));
        manager.applyCondition(p, SpecialCondition.BURNED); manager.applyCondition(p, SpecialCondition.POISONED);
        manager.processBetweenTurns(ps);
        assertThat(p.damage()).isEqualTo(30);
        assertThat(p.conditions()).contains(SpecialCondition.BURNED, SpecialCondition.POISONED);
    }
    @Test void setupDrawsHandAndDetectsBasic() {
        var ps = new PlayerGameState(UUID.randomUUID(), List.of(TestCards.basic("p", "Pika"), TestCards.energy("e", true), TestCards.energy("e2", true)));
        var setup = new SetupManager(); setup.drawInitialHand(ps);
        assertThat(ps.hand()).hasSize(3); assertThat(setup.hasBasicPokemon(ps)).isTrue();
    }
    @Test void turnManagerAdvancesAndVictoryDetectsNoPokemon() {
        UUID p1 = UUID.randomUUID(); UUID p2 = UUID.randomUUID(); GameState s = new GameState(UUID.randomUUID()); s.players().put(p1, new PlayerGameState(p1, List.of())); s.players().put(p2, new PlayerGameState(p2, List.of())); s.setActivePlayerId(p1); s.setPhase(TurnPhase.MAIN);
        new TurnManager().advance(s); assertThat(s.phase()).isEqualTo(TurnPhase.ATTACK);
        var result = new VictoryConditionChecker().check(s);
        assertThat(result.suddenDeath()).isTrue();
    }

    @Test void knockoutDiscardsPokemonAndAttachedCardsTakesPrizeAndVictoryDetectsNoReplacement() {
        UUID loserId = UUID.randomUUID();
        UUID winnerId = UUID.randomUUID();
        var loser = new PlayerGameState(loserId, List.of());
        var winner = new PlayerGameState(winnerId, List.of());
        var active = new InPlayPokemon(TestCards.basic("p", "Charmander"));
        active.attachedCards().add(new AttachedCard(TestCards.energy("e", true), com.tpi.pokemontcg.card.model.PokemonType.FIRE));
        active.addDamage(60);
        loser.setActive(active);
        loser.prizes().add(TestCards.energy("loser-prize", true));
        winner.setActive(new InPlayPokemon(TestCards.basic("w", "WinnerActive")));
        winner.prizes().add(TestCards.energy("prize", true));

        new KnockoutManager().resolveActiveKnockout(loser, winner);

        assertThat(loser.active()).isNull();
        assertThat(loser.discard()).extracting("id").contains("p", "e");
        assertThat(winner.hand()).extracting("id").containsExactly("prize");

        GameState state = new GameState(UUID.randomUUID());
        state.setPhase(TurnPhase.MAIN);
        state.players().put(winnerId, winner);
        state.players().put(loserId, loser);
        assertThat(new VictoryConditionChecker().check(state).winnerId()).isEqualTo(winnerId);
    }
    static class FixedRandom implements RandomProvider { private final Queue<Boolean> bools = new ArrayDeque<>(); FixedRandom(Boolean... values) { bools.addAll(List.of(values)); } public int nextInt(int bound) { return 0; } public boolean nextBoolean() { return bools.isEmpty() || bools.remove(); } }
}
