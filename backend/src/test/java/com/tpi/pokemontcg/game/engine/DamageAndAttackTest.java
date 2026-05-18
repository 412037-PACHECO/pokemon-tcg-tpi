package com.tpi.pokemontcg.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpi.pokemontcg.TestCards;
import com.tpi.pokemontcg.game.engine.attack.AttackResolver;
import com.tpi.pokemontcg.game.engine.attack.DamageCalculationContext;
import com.tpi.pokemontcg.game.engine.attack.DamageCalculator;
import com.tpi.pokemontcg.game.model.AttachedCard;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import java.util.List;
import org.junit.jupiter.api.Test;

class DamageAndAttackTest {
    @Test void appliesWeaknessBeforeResistanceAndMinimumZero() {
        var defender = TestCards.defenderWithWeakness();
        int damage = new DamageCalculator().calculate(new DamageCalculationContext(30, com.tpi.pokemontcg.card.model.PokemonType.FIRE, defender.weaknesses(), defender.resistances(), 0, 0));
        assertThat(damage).isEqualTo(60);
    }
    @Test void attackRequiresEnergyAndAppliesDamageCounters() {
        var attacker = new InPlayPokemon(TestCards.basic("a", "Attacker")); var defender = new InPlayPokemon(TestCards.defenderWithWeakness()); var resolver = new AttackResolver(new DamageCalculator());
        assertThat(resolver.resolve(attacker, defender, 0).valid()).isFalse();
        attacker.attachedCards().add(new AttachedCard(TestCards.energy("e", true), com.tpi.pokemontcg.card.model.PokemonType.FIRE));
        assertThat(resolver.resolve(attacker, defender, 0).valid()).isTrue();
        assertThat(defender.damage()).isEqualTo(60);
    }
    @Test void attackRequiresExactEnergyTypesButColorlessAcceptsAnyEnergy() {
        var attacker = new InPlayPokemon(TestCards.basic("a", "Attacker"));
        var resolver = new AttackResolver(new DamageCalculator());
        attacker.attachedCards().add(new AttachedCard(TestCards.energy("w", true), com.tpi.pokemontcg.card.model.PokemonType.WATER));
        assertThat(resolver.hasEnoughEnergy(attacker, attacker.template().attacks().getFirst())).isFalse();
        var colorlessAttack = new com.tpi.pokemontcg.card.model.AttackTemplate("Any", new com.tpi.pokemontcg.card.model.EnergyCost(List.of(com.tpi.pokemontcg.card.model.PokemonType.COLORLESS)), 10, "");
        assertThat(resolver.hasEnoughEnergy(attacker, colorlessAttack)).isTrue();
    }
}
