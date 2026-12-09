package io.github.Nudgi.entities.player;

import com.badlogic.gdx.graphics.Color;

public class LeaderboardEntry {
    private final String playerName;
    private final String pawnColorName;
    private final Color pawnTint;
    private final int treasuresCaptured;
    private final int overallScore;
    private final boolean isLastPlace;

    public LeaderboardEntry(
        String playerName,
        String pawnColorName,
        Color pawnTint,
        int treasuresCaptured,
        int overallScore,
        boolean isLastPlace
    ) {
        this.playerName = playerName;
        this.pawnColorName = pawnColorName;
        this.pawnTint = pawnTint;
        this.treasuresCaptured = treasuresCaptured;
        this.overallScore = overallScore;
        this.isLastPlace = isLastPlace;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getPawnColorName() {
        return pawnColorName;
    }

    public Color getPawnTint() {
        return pawnTint;
    }

    public int getTreasuresCaptured() {
        return treasuresCaptured;
    }

    public int getOverallScore() {
        return overallScore;
    }

    public boolean isLastPlace() {
        return isLastPlace;
    }
}
