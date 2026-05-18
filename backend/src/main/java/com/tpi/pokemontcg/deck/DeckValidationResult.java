package com.tpi.pokemontcg.deck;

import java.util.List;

public record DeckValidationResult(boolean valid, List<String> errors) {
    public static DeckValidationResult success() { return new DeckValidationResult(true, List.of()); }
    public static DeckValidationResult invalid(List<String> errors) { return new DeckValidationResult(false, List.copyOf(errors)); }
}
