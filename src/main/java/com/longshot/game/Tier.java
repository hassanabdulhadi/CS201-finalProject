package com.longshot.game;

/** Answer rarity tiers and the points each one is worth. MISS = wrong answer or time ran out. */
public enum Tier {
    MISS("Miss", 0, "miss"),
    OBVIOUS("Obvious", 10, "obvious"),
    COMMON("Common", 20, "common"),
    SOLID("Solid", 40, "solid"),
    SHARP("Sharp", 60, "sharp"),
    OBSCURE("Obscure", 80, "obscure"),
    LONG_SHOT("Long Shot", 100, "longshot");

    private final String label;
    private final int points;
    private final String css;

    Tier(String label, int points, String css) {
        this.label = label;
        this.points = points;
        this.css = css;
    }

    public String label() { return label; }
    public int points() { return points; }
    public String css() { return css; }

    /** Emoji square for the shareable result line. */
    public String square() {
        return switch (this) {
            case MISS -> "⬛";
            case OBVIOUS -> "⬜";
            case COMMON -> "🟩";
            case SOLID -> "🟦";
            case SHARP -> "🟪";
            case OBSCURE -> "🟧";
            case LONG_SHOT -> "🟨";
        };
    }
}
