package com.longshot.catalog;

import java.util.*;

/**
 * Word-level answer matching for one prompt: the fallback when the typed text is not a known spelling.
 * It lets players type the words of an answer in any order and leave out the ones that don't matter,
 * e.g. "climbing wall" or "wall climbing" for <i>Indoor Climbing Wall</i>, "tennis courts" for
 * <i>Outdoor Tennis Courts</i>, or "Bacon" for <i>Benjamin Bacon</i>.
 * <p>
 * Rule: every meaningful word typed must belong to the answer, and <b>exactly one</b> answer in the prompt may fit.
 * So vague guesses like "court", "museum" or "lab", which fit several answers, are still refused.
 * <ul>
 *   <li>{@code postings} - an <b>inverted index</b> ({@link HashMap}) from each word to the ids of the answers that
 *       contain it, so the answers containing a typed word are found in O(1).</li>
 *   <li>{@code vocab} - every indexed word in a sorted {@link ArrayList}. A prefix such as "climb" or "admin" is
 *       found with {@link Collections#binarySearch} (first word &gt;= prefix) and a short forward scan: O(log V + k).</li>
 *   <li>Candidates are narrowed by intersecting {@link LinkedHashSet}s of ids, which keeps pool order.</li>
 * </ul>
 * Extra rules:
 * <ul>
 *   <li>Filler words ("club", "team", "lab", "festival", "professor"...) may be typed or left out.</li>
 *   <li>One stray word is tolerated if at least two words matched.</li>
 *   <li>A word on its own may not be a generic place noun such as "hall" or "museum".</li>
 *   <li>For faculty, the typed words must include part of the family name: "Bacon" is enough, "Benjamin" is not.</li>
 * </ul>
 */
final class WordIndex {

    /** Words a player may add or leave out. */
    private static final Set<String> FILLER = Set.of("club", "team", "varsity", "society", "association", "organization",
            "organisation", "org", "lab", "laboratory", "group", "sport", "holiday", "break", "vacation", "festival",
            "prof", "professor", "dr", "doctor", "mr", "mrs", "ms", "teacher", "laoshi");

    /** Too generic to count as an answer when typed on its own (they may still help narrow down a longer answer). */
    private static final Set<String> SOLE_GENERIC = Set.of("hall", "building", "center", "plaza", "street", "road", "park",
            "lake", "square", "station", "temple", "museum", "garden", "town", "studio", "court", "field", "track", "area",
            "room", "office", "institute", "wall", "table", "pavilion", "market", "day", "week", "party", "dinner",
            "celebration", "gathering", "program", "master", "research", "science", "campus", "residence", "kunshan",
            "suzhou", "shanghai", "china", "chinese", "international", "global", "new", "old", "central", "south",
            "begin", "class", "exam", "final", "closing", "health", "policy", "data");

    /** Words an answer may lose when the player names it ("Zu Chongzhi" for "Zu Chongzhi Center"). */
    private static final Set<String> OMITTABLE = Set.of("indoor", "outdoor", "primary", "main", "multipurpose", "center",
            "institute", "research", "building", "hall", "kunshan", "shanghai", "suzhou", "international");

    private record Hit(Map<String, Set<String>> ids, boolean fuzzy) {
        boolean empty() { return ids.isEmpty(); }
    }

    private final List<String> poolOrder;
    private final HashMap<String, LinkedHashSet<String>> postings;
    private final HashMap<String, Set<String>> familyNames;
    private final HashMap<String, List<String>> nameWords;
    private final ArrayList<String> vocab;

    private WordIndex(List<String> poolOrder, HashMap<String, LinkedHashSet<String>> postings,
                      HashMap<String, Set<String>> familyNames, HashMap<String, List<String>> nameWords) {
        this.poolOrder = poolOrder;
        this.postings = postings;
        this.familyNames = familyNames;
        this.nameWords = nameWords;
        this.vocab = new ArrayList<>(postings.keySet());
        Collections.sort(this.vocab);
    }

    static WordIndex build(Collection<Entry> pool, Map<String, List<String>> extraAliases) {
        List<String> order = new ArrayList<>();
        HashMap<String, LinkedHashSet<String>> postings = new HashMap<>();
        HashMap<String, Set<String>> family = new HashMap<>();
        HashMap<String, List<String>> nameWords = new HashMap<>();
        for (Entry e : pool) {
            order.add(e.id());
            nameWords.put(e.id(), TextNormalizer.words(e.name().replaceAll("\\([^)]*\\)", " ")));
            LinkedHashSet<String> words = new LinkedHashSet<>();
            addWithPairs(words, TextNormalizer.words(e.name()));
            for (String alias : extraAliases.getOrDefault(e.id(), List.of())) {
                addWithPairs(words, TextNormalizer.words(alias));
            }
            String upper = e.name().toUpperCase(Locale.ROOT);
            if (upper.contains("(M)")) words.addAll(List.of("men", "man", "male"));
            if (upper.contains("(W)")) words.addAll(List.of("women", "woman", "female", "lady"));
            for (String w : words) {
                postings.computeIfAbsent(w, k -> new LinkedHashSet<>()).add(e.id());
            }
            if (e.category() == Category.PROFESSOR) {
                List<String> parts = TextNormalizer.words(e.name().replaceAll("\\([^)]*\\)", " "));
                if (parts.size() >= 2) family.put(e.id(), new HashSet<>(parts.subList(1, parts.size())));
            }
        }
        return new WordIndex(order, postings, family, nameWords);
    }

    /** Adds the words and every joined neighbour pair, so "pickle ball" and "pickleball" or "go kart" and "gokart" both work. */
    private static void addWithPairs(Set<String> out, List<String> words) {
        out.addAll(words);
        for (int i = 0; i + 1 < words.size(); i++) out.add(words.get(i) + words.get(i + 1));
    }

    Optional<AnswerIndex.Match> lookup(String typed) {
        List<String> words = mergePairs(TextNormalizer.queryWords(typed));
        if (words.isEmpty()) return Optional.empty();
        List<String> required = new ArrayList<>();
        List<String> optional = new ArrayList<>();
        for (String w : words) (FILLER.contains(w) ? optional : required).add(w);
        if (required.isEmpty()) {
            required = optional;
            optional = List.of();
        }
        if (required.size() == 1 && SOLE_GENERIC.contains(required.get(0))) return Optional.empty();

        List<Hit> hits = new ArrayList<>();
        List<String> missed = new ArrayList<>();
        boolean fuzzy = false;
        for (String q : required) {
            Hit h = find(q, false);
            if (h.empty()) {
                missed.add(q);
            } else {
                hits.add(h);
                fuzzy |= h.fuzzy();
            }
        }
        if (hits.isEmpty()) return Optional.empty();
        // short words such as "Max" or "Ben" may stand for the start of a longer one, but only next to a real match
        for (Iterator<String> it = missed.iterator(); it.hasNext(); ) {
            String q = it.next();
            Hit h = q.length() == 3 ? find(q, true) : new Hit(Map.of(), false);
            if (!h.empty()) {
                hits.add(h);
                it.remove();
            }
        }
        int matched = hits.size();
        if (!missed.isEmpty() && !(missed.size() == 1 && matched >= 2)) return Optional.empty();

        LinkedHashSet<String> candidates = new LinkedHashSet<>(poolOrder);
        for (Hit h : hits) candidates.retainAll(h.ids().keySet());
        // faculty: at least one typed word must match a family-name word of that person
        candidates.removeIf(id -> familyNames.containsKey(id)
                && hits.stream().noneMatch(h -> h.ids().containsKey(id) && !Collections.disjoint(h.ids().get(id), familyNames.get(id))));
        if (candidates.size() > 1) {
            for (String q : optional) { // typed filler words may still tell two answers apart
                Hit h = find(q, false);
                LinkedHashSet<String> narrowed = new LinkedHashSet<>(candidates);
                narrowed.retainAll(h.ids().keySet());
                if (!narrowed.isEmpty()) candidates = narrowed;
            }
        }
        if (candidates.size() > 1) { // prefer the one answer whose remaining words are all omittable
            List<String> covered = new ArrayList<>();
            for (String id : candidates) {
                List<String> rest = new ArrayList<>(nameWords.get(id));
                for (Hit h : hits) rest.removeAll(h.ids().getOrDefault(id, Set.of()));
                if (rest.stream().allMatch(w -> OMITTABLE.contains(w) || FILLER.contains(w) || w.matches("\\d+"))) covered.add(id);
            }
            if (covered.size() == 1) candidates = new LinkedHashSet<>(covered);
        }
        if (candidates.size() != 1) return Optional.empty();
        return Optional.of(new AnswerIndex.Match(List.of(candidates.iterator().next()), String.join(" ", required), fuzzy));
    }

    /**
     * Joins neighbouring typed words when the joined form is an indexed word and one of the parts is not
     * ("pickle ball" becomes "pickleball", "family mart" becomes "familymart"). "Eric Chen" stays two words.
     */
    private List<String> mergePairs(List<String> words) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            if (i + 1 < words.size() && postings.containsKey(words.get(i) + words.get(i + 1))
                    && !(postings.containsKey(words.get(i)) && postings.containsKey(words.get(i + 1)))) {
                out.add(words.get(i) + words.get(i + 1));
                i++;
            } else {
                out.add(words.get(i));
            }
        }
        return out;
    }

    /**
     * Answers containing word {@code q}: the exact word, else a word it starts (4+ letters, or 3 if {@code shortPrefix}),
     * else a word within a small typo (same first letter; 1 edit, 2 for words of 10+ letters).
     */
    private Hit find(String q, boolean shortPrefix) {
        Map<String, Set<String>> ids = new LinkedHashMap<>();
        LinkedHashSet<String> exact = postings.get(q);
        if (exact != null) {
            for (String id : exact) ids.computeIfAbsent(id, k -> new HashSet<>()).add(q);
            return new Hit(ids, false);
        }
        boolean han = q.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN);
        if (han) {
            if (q.codePointCount(0, q.length()) >= 2) {
                for (String w : vocab) if (w.contains(q)) collect(ids, w);
            }
            return new Hit(ids, false);
        }
        if (q.length() >= 4 || (shortPrefix && q.length() == 3)) {
            int pos = Collections.binarySearch(vocab, q);
            for (int i = pos >= 0 ? pos : -pos - 1; i < vocab.size() && vocab.get(i).startsWith(q); i++) collect(ids, vocab.get(i));
            if (!ids.isEmpty()) return new Hit(ids, false);
        }
        if (q.length() >= 5 && !shortPrefix) {
            int max = q.length() >= 10 ? 2 : 1;
            for (String w : vocab) {
                if (w.length() >= 4 && w.charAt(0) == q.charAt(0) && TextNormalizer.editDistance(q, w, max) <= max) collect(ids, w);
            }
        }
        return new Hit(ids, !ids.isEmpty());
    }

    private void collect(Map<String, Set<String>> ids, String word) {
        for (String id : postings.get(word)) ids.computeIfAbsent(id, k -> new HashSet<>()).add(word);
    }

    int wordCount() { return vocab.size(); }
}
