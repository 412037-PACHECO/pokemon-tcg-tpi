package com.tpi.pokemontcg.game.model;

import com.tpi.pokemontcg.card.model.CardTemplate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class InPlayPokemon {
    private CardTemplate template;
    private final List<CardTemplate> evolutionStack = new ArrayList<>();
    private final List<AttachedCard> attachedCards = new ArrayList<>();
    private final EnumSet<SpecialCondition> conditions = EnumSet.noneOf(SpecialCondition.class);
    private int damageCounters;
    private boolean enteredThisTurn = true;
    private boolean evolvedThisTurn;

    public InPlayPokemon(CardTemplate template) { this.template = template; this.evolutionStack.add(template); }
    public CardTemplate template() { return template; }
    public List<AttachedCard> attachedCards() { return attachedCards; }
    public List<CardTemplate> evolutionStack() { return evolutionStack; }
    public EnumSet<SpecialCondition> conditions() { return conditions; }
    public int damageCounters() { return damageCounters; }
    public void addDamage(int damage) { this.damageCounters += Math.max(0, damage / 10); }
    public int damage() { return damageCounters * 10; }
    public boolean isKnockedOut() { return template.hp() != null && damage() >= template.hp(); }
    public boolean enteredThisTurn() { return enteredThisTurn; }
    public void markTurnStarted() { enteredThisTurn = false; evolvedThisTurn = false; }
    public boolean evolvedThisTurn() { return evolvedThisTurn; }
    public void evolve(CardTemplate evolution) { this.template = evolution; this.evolutionStack.add(evolution); this.evolvedThisTurn = true; this.conditions.clear(); }
    public List<CardTemplate> allCardsForDiscard() { return evolutionStack; }
    public void restoreDamageCounters(int damageCounters) { this.damageCounters = Math.max(0, damageCounters); }
    public void restoreEnteredThisTurn(boolean enteredThisTurn) { this.enteredThisTurn = enteredThisTurn; }
    public void restoreEvolvedThisTurn(boolean evolvedThisTurn) { this.evolvedThisTurn = evolvedThisTurn; }
}
