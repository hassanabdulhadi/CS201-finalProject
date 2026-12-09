package com.longshot.catalog;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * The data-driven starting guess of how <em>rare</em> an answer is, before any players have answered.
 * <p>
 * It reuses the deterministic DKU COLLECT rarity score (0-100, higher = rarer):
 * <pre>score = 0.40 x Scarcity + 0.30 x Difficulty + 0.20 x Newness + 0.10 x Distinctiveness</pre>
 * Scarcity: small categories and small groups are rarer. Difficulty: farther places (Haversine distance from DKU)
 * and event-only items are rarer. Newness: only verified dates count. Distinctiveness: a documented unique feature.
 * <p>
 * Two familiarity signals from the same public data then adjust it (lower = more familiar):
 * <ul>
 *   <li>Cross-mentions: each other entry that names this one (a lab page naming its PI, news naming a sport)
 *       makes it more familiar: -10 per mention, at most -30. This is a tiny corpus-frequency count.</li>
 *   <li>Faculty title wording: each extra role in the title ("... / Director of ...") -8 (at most -24);
 *       "Visiting" +12, "Adjunct" +15, research-only titles +10 (less classroom exposure).</li>
 * </ul>
 * This is a proxy, not a survey of what students know. The crowd component in
 * {@link com.longshot.game.RarityScorer} takes over as real answers come in.
 */
public final class FamiliarityPrior {

    private FamiliarityPrior() { }

    private static final java.util.regex.Pattern RESEARCH_TITLE =
            java.util.regex.Pattern.compile("(?i)\\bresearch (assistant |associate )?(professor|scientist|fellow)|postdoc");

    /** Rarity score for each non-archived entry, keyed by id. Uses a {@link HashMap} for O(1) lookups. */
    public static Map<String, Integer> scores(Collection<Entry> all, Map<String, Integer> mentions, LocalDate today) {
        EnumMap<Category, Integer> catCount = new EnumMap<>(Category.class);
        HashMap<String, Integer> groupCount = new HashMap<>();
        for (Entry e : all) {
            if (e.archived()) continue;
            catCount.merge(e.category(), 1, Integer::sum);
            groupCount.merge(groupKey(e), 1, Integer::sum);
        }
        int maxCat = catCount.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        HashMap<String, Integer> out = new HashMap<>();
        for (Entry e : all) {
            if (e.archived()) continue;
            int base = score(e, catCount.getOrDefault(e.category(), 1), groupCount.getOrDefault(groupKey(e), 1), maxCat, today);
            out.put(e.id(), clamp(base + adjustment(e, mentions.getOrDefault(e.id(), 0))));
        }
        return out;
    }

    /** Familiarity adjustment (negative = more familiar = less rare). */
    static int adjustment(Entry e, int mentionCount) {
        int adj = -10 * Math.min(mentionCount, 3);
        if (e.category() == Category.PROFESSOR && e.subtitle() != null) {
            String t = e.subtitle();
            int extraRoles = t.split("\\s*/\\s*").length - 1;
            adj -= 8 * Math.min(extraRoles, 3);
            if (t.matches("(?is).*\\bvisiting\\b.*")) adj += 12;
            if (t.matches("(?is).*\\badjunct\\b.*")) adj += 15;
            if (RESEARCH_TITLE.matcher(t).find()) adj += 10;
        }
        return adj;
    }

    static String groupKey(Entry e) { return e.category() + "|" + (e.group() == null ? "" : e.group()); }

    static int score(Entry e, int nCat, int nGroup, int maxCat, LocalDate today) {
        double categoryScarcity = 100.0 * (1.0 - (double) nCat / maxCat);
        double groupScarcity = 100.0 * (1.0 - (double) (nGroup - 1) / nCat);
        int scarcity = clamp((int) Math.round(0.5 * categoryScarcity + 0.5 * groupScarcity));

        int difficulty = 25;
        if ("EVENT_CODE".equalsIgnoreCase(e.discoveryMethod())) {
            difficulty = 100;
        } else if ("LOCATION".equalsIgnoreCase(e.discoveryMethod()) && e.hasCoordinates()) {
            double d = GeoUtils.distanceFromDku(e.latitude(), e.longitude());
            difficulty = d < 500 ? 20 : d < 2_000 ? 40 : d < 8_000 ? 60 : d < 20_000 ? 80 : 100;
        }

        int newness = 0;
        if (e.keyDate() != null && e.dateVerified()) {
            long days = ChronoUnit.DAYS.between(e.keyDate(), today);
            boolean timeLimited = e.category() == Category.EVENT_TRADITION || days < 0;
            if (timeLimited) {
                newness = (days <= 3 && days >= -30) ? 100 : (days < -30 && days >= -180) ? 70 : days < -180 ? 50
                        : days <= 30 ? 60 : days <= 365 ? 35 : 15;
            } else {
                newness = days <= 365 ? 100 : days <= 730 ? 75 : days <= 1095 ? 50 : days <= 1825 ? 25 : 10;
            }
        }

        int distinct = (e.distinctiveReason() != null && !e.distinctiveReason().isBlank()) ? 100 : nGroup == 1 ? 50 : 0;
        return clamp((int) Math.round(0.40 * scarcity + 0.30 * difficulty + 0.20 * newness + 0.10 * distinct));
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }
}
