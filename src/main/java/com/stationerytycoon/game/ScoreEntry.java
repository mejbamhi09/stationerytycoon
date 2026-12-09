package com.stationerytycoon.game;

import com.stationerytycoon.model.Saveable;

/** One line of the leaderboard file. */
public class ScoreEntry implements Saveable, Comparable<ScoreEntry> {

    private final String playerName;
    private final String businessName;
    private final String difficulty;
    private final boolean won;
    private final int daysPlayed;
    private final int money;
    private final int score;

    public ScoreEntry(String playerName, String businessName, String difficulty,
                      boolean won, int daysPlayed, int money, int score) {
        this.playerName = playerName;
        this.businessName = businessName;
        this.difficulty = difficulty;
        this.won = won;
        this.daysPlayed = daysPlayed;
        this.money = money;
        this.score = score;
    }

    /** Builds a score from a finished game. */
    public static ScoreEntry fromGame(GameManager game) {
        return new ScoreEntry(game.getPlayerName(), game.getBusinessName(), game.getDifficulty().name(),
                game.isWon(), game.getCurrentDay() - 1, (int) Math.round(game.getMoney()), game.calculateScore());
    }

    public String getPlayerName() { return playerName; }
    public String getBusinessName() { return businessName; }
    public String getDifficulty() { return difficulty; }
    public boolean isWon() { return won; }
    public int getDaysPlayed() { return daysPlayed; }
    public int getMoney() { return money; }
    public int getScore() { return score; }

    @Override
    public int compareTo(ScoreEntry other) {
        return Integer.compare(other.score, this.score);   // highest score first
    }

    @Override
    public String toSaveLine() {
        return playerName + "|" + businessName + "|" + difficulty + "|" + (won ? "WIN" : "LOSE")
                + "|" + daysPlayed + "|" + money + "|" + score;
    }

    @Override
    public String toString() {
        return playerName + " - " + score + " pts (" + (won ? "WIN" : "LOSE") + ")";
    }
}