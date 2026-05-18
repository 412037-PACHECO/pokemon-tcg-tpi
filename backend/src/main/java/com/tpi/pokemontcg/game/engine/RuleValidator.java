package com.tpi.pokemontcg.game.engine;

import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.model.TrainerType;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.SpecialCondition;
import com.tpi.pokemontcg.game.model.TurnPhase;
import java.util.UUID;

public class RuleValidator {
    public ValidationResult canPlaceOnBench(GameState state, UUID playerId, CardTemplate card) {
        if (state.phase() != TurnPhase.MAIN) return ValidationResult.invalid("Must be in MAIN phase");
        if (!card.isBasicPokemon()) return ValidationResult.invalid("Only Basic Pokemon can be benched");
        if (state.player(playerId).bench().size() >= 5) return ValidationResult.invalid("Bench is full");
        return ValidationResult.ok();
    }
    public ValidationResult canAttachEnergy(GameState state, UUID playerId, CardTemplate card) {
        if (state.phase() != TurnPhase.MAIN) return ValidationResult.invalid("Must be in MAIN phase");
        if (card.cardType() != CardType.ENERGY) return ValidationResult.invalid("Card is not Energy");
        if (state.turnFlags().energyAttachedThisTurn) return ValidationResult.invalid("Energy already attached this turn");
        return ValidationResult.ok();
    }
    public ValidationResult canPlayTrainer(GameState state, CardTemplate card) {
        if (state.phase() != TurnPhase.MAIN) return ValidationResult.invalid("Must be in MAIN phase");
        if (card.cardType() != CardType.TRAINER) return ValidationResult.invalid("Card is not Trainer");
        if (card.trainerType() == TrainerType.SUPPORTER && state.turnFlags().supporterPlayedThisTurn) return ValidationResult.invalid("Supporter already played");
        if (card.trainerType() == TrainerType.STADIUM && state.turnFlags().stadiumPlayedThisTurn) return ValidationResult.invalid("Stadium already played");
        return ValidationResult.ok();
    }
    public ValidationResult canRetreat(GameState state, UUID playerId) {
        InPlayPokemon active = state.player(playerId).active();
        if (state.phase() != TurnPhase.MAIN) return ValidationResult.invalid("Must be in MAIN phase");
        if (state.turnFlags().retreatedThisTurn) return ValidationResult.invalid("Already retreated");
        if (active.conditions().contains(SpecialCondition.ASLEEP) || active.conditions().contains(SpecialCondition.PARALYZED)) return ValidationResult.invalid("Cannot retreat while Asleep or Paralyzed");
        if (state.player(playerId).bench().isEmpty()) return ValidationResult.invalid("Bench is empty");
        return ValidationResult.ok();
    }
    public ValidationResult canEvolve(GameState state, UUID playerId, InPlayPokemon target, CardTemplate evolution) {
        if (state.phase() != TurnPhase.MAIN) return ValidationResult.invalid("Must be in MAIN phase");
        if (state.turnFlags().firstTurnOfGame) return ValidationResult.invalid("Cannot evolve on first turn");
        if (target.enteredThisTurn() || target.evolvedThisTurn()) return ValidationResult.invalid("Pokemon cannot evolve this turn");
        if (evolution.evolvesFrom() == null || !evolution.evolvesFrom().equals(target.template().name())) return ValidationResult.invalid("Evolution name mismatch");
        return ValidationResult.ok();
    }
    public ValidationResult canAttack(GameState state, UUID playerId, int attackIndex) {
        if (state.phase() != TurnPhase.ATTACK) return ValidationResult.invalid("Must be in ATTACK phase");
        if (state.turnFlags().firstTurnOfGame && state.activePlayerId().equals(playerId)) return ValidationResult.invalid("Starting player cannot attack first turn");
        if (attackIndex < 0 || attackIndex >= state.player(playerId).active().template().attacks().size()) return ValidationResult.invalid("Invalid attack");
        return ValidationResult.ok();
    }
}
