package com.longshot.game;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Prompt;
import com.longshot.config.GameProperties;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

/**
 * Picks the same 7 prompts for every player on a given Asia/Shanghai date.
 * <ol>
 *   <li>Copy all prompts into an {@link ArrayList} and shuffle it with a {@link Random} seeded by the date
 *       (deterministic: same date, same order, on every server).</li>
 *   <li>Walk the shuffled list and take prompts while respecting per-topic caps (at most 2 faculty prompts,
 *       1 of every other topic), tracked in a {@link HashMap} topic -> count.</li>
 *   <li>Avoid yesterday's prompts (a {@link HashSet}) when enough others are left.</li>
 * </ol>
 */
@Component
public class DailySchedule {

    private static final Map<String, Integer> TOPIC_CAPS = Map.of("faculty", 2);
    private static final int DEFAULT_CAP = 1;

    private final Catalog catalog;
    private final int perDay;

    public DailySchedule(Catalog catalog, GameProperties props) {
        this.catalog = catalog;
        this.perDay = props.promptsPerDay();
    }

    public List<Prompt> promptsFor(LocalDate day) {
        Set<String> yesterday = new HashSet<>();
        for (Prompt p : pick(day.minusDays(1), Set.of())) yesterday.add(p.id());
        return pick(day, yesterday);
    }

    /**
     * Prompts for any run. Daily and practice runs use the date's shared set. A free-play run uses its own random
     * set, seeded by player and run number (so a reload shows the same prompts), avoiding the previous free run's prompts.
     */
    public List<Prompt> promptsFor(RunKey run, long playerId) {
        if (!run.isFree()) return promptsFor(run.day());
        Set<String> previous = new HashSet<>();
        if (run.runNo() > 1) {
            for (Prompt p : pickSeeded(freeSeed(playerId, run.runNo() - 1), Set.of())) previous.add(p.id());
        }
        return pickSeeded(freeSeed(playerId, run.runNo()), previous);
    }

    private static long freeSeed(long playerId, int runNo) { return playerId * 2_654_435_761L + runNo * 40_503L + 17L; }

    private List<Prompt> pick(LocalDate day, Set<String> avoid) {
        return pickSeeded(day.toEpochDay() * 1_000_003L + 7919L, avoid);
    }

    private List<Prompt> pickSeeded(long seed, Set<String> avoid) {
        ArrayList<Prompt> all = new ArrayList<>(catalog.prompts());
        Collections.shuffle(all, new Random(seed));
        List<Prompt> chosen = takeWithCaps(all, avoid);
        if (chosen.size() < perDay) {
            chosen = takeWithCaps(all, Set.of());
        }
        return List.copyOf(chosen);
    }

    private List<Prompt> takeWithCaps(List<Prompt> shuffled, Set<String> avoid) {
        HashMap<String, Integer> perTopic = new HashMap<>();
        ArrayList<Prompt> out = new ArrayList<>(perDay);
        for (Prompt p : shuffled) {
            if (out.size() == perDay) break;
            if (avoid.contains(p.id())) continue;
            int used = perTopic.getOrDefault(p.topic(), 0);
            if (used >= TOPIC_CAPS.getOrDefault(p.topic(), DEFAULT_CAP)) continue;
            perTopic.put(p.topic(), used + 1);
            out.add(p);
        }
        return out;
    }

    public int perDay() { return perDay; }
}
