package com.tpi.pokemontcg.game.engine;
public class CoinFlipService {
    private final RandomProvider random;
    public CoinFlipService(RandomProvider random) { this.random = random; }
    public boolean heads() { return random.nextBoolean(); }
}
