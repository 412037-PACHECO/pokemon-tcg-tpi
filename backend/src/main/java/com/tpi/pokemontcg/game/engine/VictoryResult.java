package com.tpi.pokemontcg.game.engine;

import java.util.UUID;

public record VictoryResult(boolean gameOver, UUID winnerId, boolean suddenDeath, String reason) {}
