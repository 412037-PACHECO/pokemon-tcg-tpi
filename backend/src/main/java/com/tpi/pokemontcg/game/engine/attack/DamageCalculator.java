package com.tpi.pokemontcg.game.engine.attack;

public class DamageCalculator {
    public int calculate(DamageCalculationContext context) {
        int damage = Math.max(0, context.baseDamage() + context.attackerModifier());
        if (damage == 0) return 0;
        final int afterModifiers = damage;
        damage = context.weaknesses().stream()
                .filter(w -> w.type() == context.attackerType())
                .findFirst().map(w -> afterModifiers * w.multiplier()).orElse(afterModifiers);
        final int afterWeakness = damage;
        damage = context.resistances().stream()
                .filter(r -> r.type() == context.attackerType())
                .findFirst().map(r -> Math.max(0, afterWeakness - r.reduction())).orElse(afterWeakness);
        return Math.max(0, damage + context.defenderModifier());
    }
}
