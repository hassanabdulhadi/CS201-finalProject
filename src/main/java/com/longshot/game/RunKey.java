package com.longshot.game;

import java.time.LocalDate;

/**
 * Identifies one run of 7 prompts.
 * <ul>
 *   <li>{@code DAILY} - today's shared prompts; counts for the daily/all-time leaderboards. One per day.</li>
 *   <li>{@code PRACTICE} - replay of a past day's shared prompts; never counts.</li>
 *   <li>{@code FREE} - unlimited runs, each with a fresh random set of prompts; {@code runNo} 1, 2, 3 ...
 *       Counts for the "best free-play run" board and the collection.</li>
 * </ul>
 */
public record RunKey(Mode mode, LocalDate day, int runNo) {

    public enum Mode { DAILY, PRACTICE, FREE }

    public static RunKey daily(LocalDate day) { return new RunKey(Mode.DAILY, day, 0); }

    public static RunKey practice(LocalDate day) { return new RunKey(Mode.PRACTICE, day, 0); }

    public static RunKey free(LocalDate day, int runNo) { return new RunKey(Mode.FREE, day, runNo); }

    public boolean isDaily() { return mode == Mode.DAILY; }
    public boolean isPractice() { return mode == Mode.PRACTICE; }
    public boolean isFree() { return mode == Mode.FREE; }

    public String label() {
        return switch (mode) {
            case DAILY -> "Today's run · " + day;
            case PRACTICE -> "Practice run · " + day;
            case FREE -> "Free play · run #" + runNo;
        };
    }
}
