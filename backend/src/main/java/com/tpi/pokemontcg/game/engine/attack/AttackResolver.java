package com.tpi.pokemontcg.game.engine.attack;

import com.tpi.pokemontcg.card.model.AttackTemplate;
import com.tpi.pokemontcg.card.model.PokemonType;
import com.tpi.pokemontcg.game.engine.ValidationResult;
import com.tpi.pokemontcg.game.model.AttachedCard;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import java.util.ArrayList;
import java.util.List;

public class AttackResolver {
    private final DamageCalculator calculator;
    public AttackResolver(DamageCalculator calculator) { this.calculator = calculator; }
    public ValidationResult resolve(InPlayPokemon attacker, InPlayPokemon defender, int attackIndex) {
        AttackTemplate attack = attacker.template().attacks().get(attackIndex);
        if (!hasEnoughEnergy(attacker, attack)) return ValidationResult.invalid("Not enough energy");
        PokemonType attackerType = attacker.template().pokemonTypes().isEmpty() ? PokemonType.COLORLESS : attacker.template().pokemonTypes().getFirst();
        int damage = calculator.calculate(new DamageCalculationContext(attack.baseDamage(), attackerType, defender.template().weaknesses(), defender.template().resistances(), 0, 0));
        defender.addDamage(damage);
        // MVP limitation: complex printed attack text/effects are not interpreted yet.
        return ValidationResult.ok();
    }
    public boolean hasEnoughEnergy(InPlayPokemon attacker, AttackTemplate attack) {
        List<PokemonType> available = new ArrayList<>(attacker.attachedCards().stream().map(AttachedCard::providesType).toList());
        for (PokemonType required : attack.cost().types()) {
            if (required == PokemonType.COLORLESS) continue;
            if (!available.remove(required)) return false;
        }
        long remainingRequirements = attack.cost().types().stream().filter(PokemonType.COLORLESS::equals).count();
        return available.size() >= remainingRequirements;
    }
}
