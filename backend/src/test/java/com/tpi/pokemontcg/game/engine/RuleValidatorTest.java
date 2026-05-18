package com.tpi.pokemontcg.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpi.pokemontcg.TestCards;
import com.tpi.pokemontcg.card.model.TrainerType;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import com.tpi.pokemontcg.game.model.SpecialCondition;
import com.tpi.pokemontcg.game.model.TurnPhase;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RuleValidatorTest {
    private final RuleValidator validator = new RuleValidator();
    @Test void validatesMainActionLimitsWithoutMutation() {
        UUID p = UUID.randomUUID(); GameState s = new GameState(UUID.randomUUID()); s.players().put(p, new PlayerGameState(p, List.of())); s.setPhase(TurnPhase.MAIN);
        assertThat(validator.canPlaceOnBench(s, p, TestCards.basic("p", "Pika")).valid()).isTrue();
        s.turnFlags().energyAttachedThisTurn = true;
        assertThat(validator.canAttachEnergy(s, p, TestCards.energy("e", true)).valid()).isFalse();
        s.turnFlags().supporterPlayedThisTurn = true;
        assertThat(validator.canPlayTrainer(s, TestCards.trainer("sup", "Supporter", TrainerType.SUPPORTER, false)).valid()).isFalse();
    }
    @Test void retreatBlockedByAsleepAndEvolveBlockedFirstTurn() {
        UUID p = UUID.randomUUID(); GameState s = new GameState(UUID.randomUUID()); var ps = new PlayerGameState(p, List.of()); ps.setActive(new InPlayPokemon(TestCards.basic("p", "Pika"))); ps.active().conditions().add(SpecialCondition.ASLEEP); s.players().put(p, ps); s.setPhase(TurnPhase.MAIN);
        assertThat(validator.canRetreat(s, p).valid()).isFalse();
        assertThat(validator.canEvolve(s, p, ps.active(), TestCards.stage1("r", "Raichu", "Pika")).valid()).isFalse();
    }
}
