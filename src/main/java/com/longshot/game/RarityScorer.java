package com.longshot.game;

import com.longshot.catalog.Entry;
import com.longshot.catalog.Prompt;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Decides how many points a correct answer is worth.
 *
 * <h2>Idea</h2>
 * An answer is rare when few people would give it. We estimate each answer's share of all answers to the prompt
 * and compare it with an even split:
 * <pre>
 *   share(a)  = (crowdCount(a) + K x prior(a)) / (crowdTotal + K)     smoothed (Bayesian) share
 *   ratio(a)  = share(a) x poolSize                                      1.0 = exactly average
 *   points    = POINTS_BY_RATIO.floorEntry(ratio)                        rarer = lower ratio = more points
 * </pre>
 * <ul>
 *   <li>{@code prior(a)} comes from the deterministic catalog rarity score
 *       ({@link com.longshot.catalog.FamiliarityPrior}): weight = e^((50 - score) / 10), normalised over the pool.</li>
 *   <li>{@code crowdCount(a)} is how many earlier players gave answer {@code a} to this prompt (any day).</li>
 *   <li>{@code K = max(20, 2 x poolSize)} pseudo-answers, so a handful of players cannot flip a tier at once.</li>
 * </ul>
 * With no players yet the prior alone decides; as answers come in, real popularity takes over.
 * The tier is fixed at the moment of answering, so a player's stored score never changes afterwards.
 * <p>
 * {@code POINTS_BY_RATIO} is a {@link TreeMap}: {@code floorEntry} finds the band for a ratio in O(log n).
 */
@Component
public class RarityScorer {

    /** ratio lower bound -> tier. */
    static final TreeMap<Double, Tier> TIER_BY_RATIO = new TreeMap<>();
    static {
        TIER_BY_RATIO.put(0.0, Tier.LONG_SHOT);
        TIER_BY_RATIO.put(0.25, Tier.OBSCURE);
        TIER_BY_RATIO.put(0.5, Tier.SHARP);
        TIER_BY_RATIO.put(0.9, Tier.SOLID);
        TIER_BY_RATIO.put(1.5, Tier.COMMON);
        TIER_BY_RATIO.put(2.5, Tier.OBVIOUS);
    }

    public static final int MIN_PSEUDO = 20;

    public record Scored(Entry entry, Tier tier, int priorScore, long crowdCount, long crowdTotal, double share, double ratio) {
        public int points() { return tier.points(); }

        public String explanation(int poolSize) {
            return String.format(Locale.ROOT,
                    "%s: %d of %d earlier answers to this prompt (%.1f%% after smoothing; an even split over %d answers would be %.1f%%). "
                            + "Catalog rarity prior %d/100. Ratio %.2f -> %s, %d points.",
                    entry.name(), crowdCount, crowdTotal, share * 100, poolSize, 100.0 / poolSize, priorScore, ratio,
                    tier.label(), tier.points());
        }
    }

    public static Tier tierFor(double ratio) {
        return TIER_BY_RATIO.floorEntry(Math.max(0.0, ratio)).getValue();
    }

    static double priorWeight(int rarityScore) {
        return Math.exp((50.0 - rarityScore) / 10.0);
    }

    /**
     * Scores every answer in a prompt's pool.
     *
     * @param prior     catalog rarity score per entry id
     * @param crowd     earlier answer counts per entry id (missing = 0)
     * @return a {@link LinkedHashMap} in pool order, entry id -> score
     */
    public LinkedHashMap<String, Scored> scorePool(Prompt prompt, Map<String, Integer> prior, Map<String, Long> crowd) {
        List<Entry> pool = prompt.pool();
        int n = pool.size();
        double weightSum = 0;
        double[] w = new double[n];
        for (int i = 0; i < n; i++) {
            w[i] = priorWeight(prior.getOrDefault(pool.get(i).id(), 50));
            weightSum += w[i];
        }
        long total = 0;
        for (Entry e : pool) total += crowd.getOrDefault(e.id(), 0L);
        double k = Math.max(MIN_PSEUDO, 2.0 * n);

        LinkedHashMap<String, Scored> out = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            Entry e = pool.get(i);
            long c = crowd.getOrDefault(e.id(), 0L);
            double share = (c + k * (w[i] / weightSum)) / (total + k);
            double ratio = share * n;
            out.put(e.id(), new Scored(e, tierFor(ratio), prior.getOrDefault(e.id(), 50), c, total, share, ratio));
        }
        return out;
    }

    public Scored score(Prompt prompt, String entryId, Map<String, Integer> prior, Map<String, Long> crowd) {
        Scored s = scorePool(prompt, prior, crowd).get(entryId);
        if (s == null) throw new IllegalArgumentException(entryId + " is not an answer to " + prompt.id());
        return s;
    }

    /** Pool grouped by tier, most obvious first. {@link EnumMap} keeps tier order; lists keep pool order. */
    public EnumMap<Tier, List<Scored>> byTier(Collection<Scored> scored) {
        EnumMap<Tier, List<Scored>> m = new EnumMap<>(Tier.class);
        for (Scored s : scored) m.computeIfAbsent(s.tier(), t -> new ArrayList<>()).add(s);
        return m;
    }
}
