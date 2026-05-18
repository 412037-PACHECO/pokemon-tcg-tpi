package com.tpi.pokemontcg.game.engine;
import java.util.Random;
public class DefaultRandomProvider implements RandomProvider {
    private final Random random = new Random();
    public int nextInt(int bound) { return random.nextInt(bound); }
    public boolean nextBoolean() { return random.nextBoolean(); }
}
