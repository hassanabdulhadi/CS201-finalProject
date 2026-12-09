package com.longshot.catalog;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns typed answers and catalog names into comparison keys, and derives the accepted spellings (aliases) of a name.
 * <p>
 * Key rule: Unicode-decompose, drop accents, lower-case, "&amp;" becomes "and", then keep only letters and digits.
 * So "Mid-Autumn", "mid autumn" and "MidAutumn" all become {@code midautumn}. Chinese characters are letters and are kept.
 */
public final class TextNormalizer {

    private static final Pattern PAREN = Pattern.compile("\\s*\\(([^)]*)\\)");
    private static final Pattern TRAILING_YEAR = Pattern.compile("\\s+(19|20)\\d{2}$");
    private static final List<String> PREFIXES = List.of("dku ", "duke kunshan university ", "duke kunshan ", "the ");
    private static final List<String> SUFFIXES = List.of(" laboratory", " lab", " research group", " group", " club",
            " water town", " ancient town", " holiday", " break", " organization");
    private static final int MIN_KEY_LENGTH = 3;

    private TextNormalizer() { }

    public static String key(String text) {
        if (text == null) {
            return "";
        }
        String s = Normalizer.normalize(text, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
        s = s.toLowerCase(Locale.ROOT).replace("&", "and");
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) {
                out.appendCodePoint(cp);
            }
            i += Character.charCount(cp);
        }
        return out.toString();
    }

    /**
     * All accepted keys for an entry: its full name plus mechanical variants (no "DKU"/"The" prefix, no "Lab"/"Club"
     * suffix, no year, the part before a colon, an acronym in brackets, Men's/Women's for (M)/(W), and for people the
     * reversed name order). A {@link LinkedHashSet} keeps insertion order (full name first) and removes duplicates.
     */
    public static Set<String> aliasKeys(Entry e) {
        Set<String> spellings = new LinkedHashSet<>();
        String name = e.name().trim();
        spellings.add(name);

        String base = name;
        Matcher m = PAREN.matcher(name);
        while (m.find()) {
            String inside = m.group(1).trim();
            if (inside.equalsIgnoreCase("M")) {
                String noParen = PAREN.matcher(name).replaceAll("").trim();
                String sport = stripPrefixes(noParen);
                spellings.add("Men's " + sport);
                spellings.add("Mens " + sport);
                spellings.add("Men " + sport);
            } else if (inside.equalsIgnoreCase("W")) {
                String noParen = PAREN.matcher(name).replaceAll("").trim();
                String sport = stripPrefixes(noParen);
                spellings.add("Women's " + sport);
                spellings.add("Womens " + sport);
                spellings.add("Women " + sport);
            } else if (!inside.isEmpty() && !inside.matches(".*\\p{IsHan}.*")) {
                spellings.add(inside); // acronym such as SMIIP, HEMA, DKCD
            } else if (!inside.isEmpty()) {
                spellings.add(inside); // Chinese name in brackets
            }
        }
        base = PAREN.matcher(base).replaceAll("").trim();
        spellings.add(base);
        int colon = base.indexOf(':');
        if (colon > 0) {
            spellings.add(base.substring(0, colon).trim());
        }

        // prefix/suffix/year stripping, applied to every spelling found so far (two rounds is enough for "The X Lab")
        for (int round = 0; round < 2; round++) {
            for (String s : List.copyOf(spellings)) {
                String lower = s.toLowerCase(Locale.ROOT);
                String y = TRAILING_YEAR.matcher(s).replaceAll("");
                spellings.add(y);
                spellings.add(stripPrefixes(s));
                for (String suf : SUFFIXES) {
                    if (lower.endsWith(suf)) {
                        spellings.add(s.substring(0, s.length() - suf.length()));
                    }
                }
                if (e.category() == Category.KUNSHAN_DISCOVERY) {
                    if (lower.startsWith("kunshan ")) spellings.add(s.substring(8));
                    if (lower.endsWith(" kunshan")) spellings.add(s.substring(0, s.length() - 8));
                }
            }
        }

        if (e.category() == Category.PROFESSOR) {
            String[] t = base.split("\\s+");
            if (t.length >= 2) {
                spellings.add(t[t.length - 1] + " " + String.join(" ", java.util.Arrays.copyOf(t, t.length - 1)));
            }
            if (t.length >= 3) {
                spellings.add(t[0] + " " + t[t.length - 1]);
            }
        }

        Set<String> keys = new LinkedHashSet<>();
        for (String s : spellings) {
            String k = key(s);
            if (k.length() >= MIN_KEY_LENGTH || (k.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) && k.length() >= 2)) {
                keys.add(k);
            }
        }
        return keys;
    }

    /** Filler a player may add around an answer. */
    private static final List<String> QUERY_PREFIXES = List.of("duke kunshan university ", "duke kunshan ", "dku's ", "dkus ",
            "dku ", "the ", "a ", "an ");
    private static final List<String> QUERY_SUFFIXES = List.of(" sports club", " sport club", " club", " team", " varsity",
            " society", " association", " organization", " organisation", " lab", " laboratory", " group", " at dku", " dku");

    /**
     * Comparison keys to try for a typed answer, most literal first: as typed, then with filler words like
     * "DKU", "The", "club" or "team" removed (repeatedly, so "the DKU volleyball club team" also works).
     * A {@link LinkedHashSet} keeps the order and drops duplicates.
     */
    public static List<String> queryVariants(String typed) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (typed == null) return List.of();
        String s = Normalizer.normalize(typed, Normalizer.Form.NFKC).trim().toLowerCase(Locale.ROOT)
                .replaceAll("[\\s\\u3000]+", " ").replaceAll("[.!?,;:]+$", "").trim();
        addKey(out, s);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String p : QUERY_PREFIXES) {
                if (s.startsWith(p) && s.length() > p.length()) {
                    s = s.substring(p.length()).trim();
                    changed = true;
                    addKey(out, s);
                }
            }
            for (String suf : QUERY_SUFFIXES) {
                if (s.endsWith(suf) && s.length() > suf.length()) {
                    s = s.substring(0, s.length() - suf.length()).trim();
                    changed = true;
                    addKey(out, s);
                }
            }
        }
        return List.copyOf(out);
    }

    /** Words ignored by word-level matching. */
    private static final Set<String> STOP_WORDS = Set.of("the", "a", "an", "of", "and", "at", "in", "on", "for", "to", "with",
            "from", "by", "dku", "dkus", "duke", "university", "its", "our", "my");

    /** Common alternative words, applied to typed text only (the catalog uses the official word on the right). */
    private static final List<String[]> SYNONYMS = List.of(
            new String[] {"ping pong", "table tennis"}, new String[] {"pingpong", "table tennis"},
            new String[] {"soccer", "football"}, new String[] {"pitch", "field"}, new String[] {"gym", "gymnasium"},
            new String[] {"centre", "center"}, new String[] {"theatre", "theater"}, new String[] {"programme", "program"},
            new String[] {"labour", "labor"}, new String[] {"uni", "university"}, new String[] {"maths", "mathematical"});

    /**
     * Splits text into comparable words for {@link WordIndex}:
     * <ul>
     *   <li>accents are dropped and text is lower-cased; "&amp;" becomes "and";</li>
     *   <li>apostrophes are removed, so "Men's" becomes "mens"; any other non-letter or non-digit separates words;</li>
     *   <li>stop words and single Latin letters are dropped;</li>
     *   <li>plurals are reduced, so "courts" becomes "court" and "studios" becomes "studio".</li>
     * </ul>
     * Chinese text stays as one word.
     */
    public static List<String> words(String text) {
        if (text == null) return List.of();
        String s = Normalizer.normalize(text, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
        s = s.toLowerCase(Locale.ROOT).replace("&", " and ").replaceAll("['\u2019]", "");
        s = s.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        List<String> out = new java.util.ArrayList<>();
        if (s.isEmpty()) return out;
        for (String w : s.split(" ")) {
            if (w.isEmpty() || STOP_WORDS.contains(w)) continue;
            if (w.length() == 1 && w.charAt(0) >= 'a' && w.charAt(0) <= 'z') continue;
            out.add(stem(w));
        }
        return out;
    }

    /** {@link #words} for typed answers, after replacing common alternative words ({@code SYNONYMS}). */
    public static List<String> queryWords(String typed) {
        if (typed == null) return List.of();
        String s = " " + Normalizer.normalize(typed, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}'\u2019&]+", " ") + " ";
        for (String[] syn : SYNONYMS) s = s.replace(" " + syn[0] + " ", " " + syn[1] + " ");
        return words(s);
    }

    /** Light plural stripping, applied the same way to catalog and typed words. */
    static String stem(String w) {
        if (w.length() > 4 && w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
        if (w.length() > 4 && w.endsWith("sses")) return w.substring(0, w.length() - 2);
        if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0, w.length() - 1);
        return w;
    }

    private static void addKey(Set<String> out, String s) {
        String k = key(s);
        if (!k.isEmpty()) out.add(k);
    }

    private static String stripPrefixes(String s) {
        String out = s;
        boolean changed = true;
        while (changed) {
            changed = false;
            String lower = out.toLowerCase(Locale.ROOT);
            for (String p : PREFIXES) {
                if (lower.startsWith(p) && out.length() > p.length()) {
                    out = out.substring(p.length());
                    changed = true;
                    break;
                }
            }
        }
        return out;
    }

    /** Levenshtein distance, stopping early once it exceeds {@code max}. O(len(a) x len(b)) time, O(len(b)) memory. */
    public static int editDistance(String a, String b, int max) {
        if (Math.abs(a.length() - b.length()) > max) {
            return max + 1;
        }
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            int rowMin = cur[0];
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
                rowMin = Math.min(rowMin, cur[j]);
            }
            if (rowMin > max) {
                return max + 1;
            }
            int[] tmp = prev; prev = cur; cur = tmp;
        }
        return prev[b.length()];
    }
}
