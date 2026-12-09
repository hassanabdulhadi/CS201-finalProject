package com.longshot.catalog;

import java.util.*;

/**
 * Answer lookup for one prompt.
 * <ul>
 *   <li>{@code sortedKeys} - an {@link ArrayList} of every accepted key, sorted, so a typed answer is found with
 *       {@link Collections#binarySearch} in O(log n).</li>
 *   <li>{@code keyToIds} - a {@link HashMap} from key to the entry id(s) it names, O(1) once the key is known.</li>
 *   <li>A key that fits several answers (e.g. "Volleyball" for the men's and the women's club) is still a valid
 *       answer: the match lists every candidate and {@link com.longshot.game.DiveService} decides which one counts.
 *       A full official name always maps to exactly its own entry.</li>
 *   <li>The typed text is tried as written and with filler stripped ("DKU", "The", "club", "team", ...), see
 *       {@link TextNormalizer#queryVariants}.</li>
 *   <li>If nothing matches exactly, a typo-tolerant fallback accepts the closest key within edit distance
 *       1 (keys of 5+ characters) or 2 (keys of 12+ characters). O(n x L^2), fine for pools of a few hundred.</li>
 *   <li>Last, {@link WordIndex} matches word by word: words in any order, filler and modifiers left out
 *       ("climbing wall" for "Indoor Climbing Wall"), accepted only if exactly one answer fits.</li>
 * </ul>
 */
public final class AnswerIndex {

    /** @param candidates entry ids this answer can mean, in pool order (usually exactly one) */
    public record Match(List<String> candidates, String matchedKey, boolean fuzzy) {
        public String entryId() { return candidates.get(0); }
        public boolean ambiguous() { return candidates.size() > 1; }
    }

    private final ArrayList<String> sortedKeys;
    private final HashMap<String, List<String>> keyToIds;
    private final WordIndex words;

    private AnswerIndex(ArrayList<String> sortedKeys, HashMap<String, List<String>> keyToIds, WordIndex words) {
        this.sortedKeys = sortedKeys;
        this.keyToIds = keyToIds;
        this.words = words;
    }

    public static AnswerIndex build(Collection<Entry> pool, Map<String, List<String>> extraAliases) {
        HashMap<String, String> primary = new HashMap<>();                     // full-name key -> id
        HashMap<String, LinkedHashSet<String>> candidates = new HashMap<>();   // any key -> ids claiming it (pool order)
        for (Entry e : pool) {
            primary.putIfAbsent(TextNormalizer.key(e.name()), e.id());
            Set<String> keys = new LinkedHashSet<>(TextNormalizer.aliasKeys(e));
            for (String alias : extraAliases.getOrDefault(e.id(), List.of())) {
                String k = TextNormalizer.key(alias);
                if (!k.isEmpty()) keys.add(k);
            }
            for (String k : keys) {
                candidates.computeIfAbsent(k, x -> new LinkedHashSet<>()).add(e.id());
            }
        }
        HashMap<String, List<String>> keyToIds = new HashMap<>();
        for (Map.Entry<String, LinkedHashSet<String>> c : candidates.entrySet()) {
            String k = c.getKey();
            keyToIds.put(k, primary.containsKey(k) ? List.of(primary.get(k)) : List.copyOf(c.getValue()));
        }
        ArrayList<String> sorted = new ArrayList<>(keyToIds.keySet());
        Collections.sort(sorted); // O(n log n) once, at startup
        return new AnswerIndex(sorted, keyToIds, WordIndex.build(pool, extraAliases));
    }

    public Optional<Match> lookup(String typed) {
        List<String> variants = TextNormalizer.queryVariants(typed);
        if (variants.isEmpty()) {
            return Optional.empty();
        }
        for (String k : variants) {
            int pos = Collections.binarySearch(sortedKeys, k); // O(log n)
            if (pos >= 0) {
                return Optional.of(new Match(keyToIds.get(sortedKeys.get(pos)), k, false));
            }
        }
        for (String k : variants) {
            Optional<Match> f = fuzzy(k);
            if (f.isPresent()) return f;
        }
        return words.lookup(typed); // word-level fallback: words in any order, unimportant words left out
    }

    private Optional<Match> fuzzy(String k) {
        if (k.length() < 5) {
            return Optional.empty();
        }
        int max = k.length() >= 12 ? 2 : 1;
        int best = max + 1;
        String bestKey = null;
        boolean tie = false;
        for (String cand : sortedKeys) {
            if (cand.length() < 5) continue;
            int d = TextNormalizer.editDistance(k, cand, max);
            if (d < best) {
                best = d;
                bestKey = cand;
                tie = false;
            } else if (d == best && d <= max && !keyToIds.get(cand).equals(keyToIds.get(bestKey))) {
                tie = true;
            }
        }
        if (bestKey == null || best > max || tie) {
            return Optional.empty();
        }
        return Optional.of(new Match(keyToIds.get(bestKey), bestKey, true));
    }

    public int keyCount() { return sortedKeys.size(); }

    /** Read-only view, sorted. */
    public List<String> keys() { return Collections.unmodifiableList(sortedKeys); }
}
