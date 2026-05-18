package com.tpi.pokemontcg.game.model;

public class TurnFlags {
    public boolean energyAttachedThisTurn;
    public boolean retreatedThisTurn;
    public boolean supporterPlayedThisTurn;
    public boolean stadiumPlayedThisTurn;
    public boolean attackUsedThisTurn;
    public boolean firstTurnOfGame = true;
    public void resetForNewTurn() { energyAttachedThisTurn = false; retreatedThisTurn = false; supporterPlayedThisTurn = false; stadiumPlayedThisTurn = false; attackUsedThisTurn = false; }
}
