package com.longshot.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Loads the researched DKU content and the prompt definitions from {@code src/main/resources/seed} at startup.
 * Nothing is fetched from the web at runtime. All structures are built once and only read afterwards.
 * <ul>
 *   <li>{@code byId} - {@link HashMap} id to entry, O(1).</li>
 *   <li>{@code entries} / prompt pools - {@link ArrayList}, in CSV order.</li>
 *   <li>{@code promptsById} - {@link LinkedHashMap}, keeps the CSV order for the schedule.</li>
 *   <li>Uniqueness of ids is enforced with a {@link HashSet}.</li>
 * </ul>
 */
@Component
public class Catalog {

    private static final Logger log = LoggerFactory.getLogger(Catalog.class);

    public static final List<String> CONTENT_FILES = List.of("professors.csv", "labs.csv", "campus_locations.csv",
            "facilities.csv", "sports.csv", "clubs.csv", "kunshan_discoveries.csv", "events.csv",
            "academic_programs.csv", "history.csv", "student_projects.csv");

    private final ArrayList<Entry> entries = new ArrayList<>();
    private final HashMap<String, Entry> byId = new HashMap<>();
    private final LinkedHashMap<String, Prompt> promptsById = new LinkedHashMap<>();
    private final HashMap<String, List<String>> aliases = new HashMap<>();
    /** Rarity prior per day; recomputed lazily because newness depends on the date. */
    private final HashMap<LocalDate, Map<String, Integer>> priorCache = new HashMap<>();
    /** How many other entries mention each entry by name (a tiny "familiarity database"). */
    private final HashMap<String, Integer> mentions = new HashMap<>();

    public Catalog() {
        try {
            load();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load seed data", e);
        }
    }

    private void load() throws IOException {
        HashSet<String> seen = new HashSet<>();
        for (String file : CONTENT_FILES) {
            for (Map<String, String> r : read(file)) {
                Entry e = toEntry(r);
                if (e == null || e.archived()) continue;
                if (!seen.add(e.id())) {
                    throw new IllegalStateException("Duplicate id in seed data: " + e.id());
                }
                entries.add(e);
                byId.put(e.id(), e);
            }
        }
        countMentions();
        for (Map<String, String> r : read("aliases.csv")) {
            String id = r.get("id").trim();
            if (!byId.containsKey(id)) {
                throw new IllegalStateException("aliases.csv refers to unknown id " + id);
            }
            aliases.put(id, Arrays.stream(r.getOrDefault("aliases", "").split("\\|")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        }
        for (Map<String, String> r : read("prompts.csv")) {
            Prompt p = buildPrompt(r);
            if (p.size() < 5) {
                throw new IllegalStateException("Prompt " + p.id() + " has only " + p.size() + " answers");
            }
            promptsById.put(p.id(), p);
        }
        log.info("Catalog: {} entries, {} prompts", entries.size(), promptsById.size());
        promptsById.values().forEach(p -> log.debug("  {} -> {} answers, {} keys", p.id(), p.size(), p.index().keyCount()));
    }

    /**
     * For each entry, counts the other entries whose text names it as a whole word (e.g. a lab page naming its PI,
     * news items naming a sport). O(n^2) regex checks once at startup (about 200k for 447 entries).
     */
    private void countMentions() {
        for (Entry e : entries) {
            String term = mentionTerm(e);
            int count = 0;
            if (term.length() >= 4) {
                Pattern p = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(term) + "(?![\\p{L}\\p{N}])");
                for (Entry other : entries) {
                    if (other != e && p.matcher(other.searchText()).find()) count++;
                }
            }
            mentions.put(e.id(), count);
        }
    }

    static String mentionTerm(Entry e) {
        String n = e.name().replaceAll("\\s*\\([^)]*\\)", "").trim();
        for (String prefix : List.of("DKU ", "The ")) {
            if (n.startsWith(prefix)) n = n.substring(prefix.length());
        }
        return n.toLowerCase(Locale.ROOT);
    }

    private Prompt buildPrompt(Map<String, String> r) {
        Set<Category> cats = EnumSet.noneOf(Category.class);
        for (String c : r.get("categories").split("\\|")) cats.add(Category.valueOf(c.trim()));
        Set<String> groups = new HashSet<>();
        String g = r.getOrDefault("groups", "");
        if (!g.isBlank()) for (String s : g.split("\\|")) groups.add(s.trim());
        String pat = r.getOrDefault("title_pattern", "");
        Pattern title = pat.isBlank() ? null : Pattern.compile(pat);

        ArrayList<Entry> pool = new ArrayList<>();
        for (Entry e : entries) {
            if (!cats.contains(e.category())) continue;
            if (!groups.isEmpty() && !groups.contains(e.group())) continue;
            if (title != null && (e.subtitle() == null || !title.matcher(e.subtitle()).find())) continue;
            pool.add(e);
        }
        return new Prompt(r.get("id").trim(), r.get("text").trim(), r.getOrDefault("topic", "").trim(), pool,
                AnswerIndex.build(pool, aliases));
    }

    private static Entry toEntry(Map<String, String> r) {
        String id = r.getOrDefault("id", "").trim();
        if (id.isEmpty()) return null;
        return new Entry(id, Category.valueOf(r.get("category").trim()), r.get("name").trim(), blankToNull(r.get("subtitle")),
                blankToNull(r.get("scarcity_group")), parseDouble(r.get("latitude")), parseDouble(r.get("longitude")),
                parseDate(r.get("key_date")), "true".equalsIgnoreCase(r.getOrDefault("date_verified", "").trim()),
                blankToNull(r.get("distinctive_reason")), blankToNull(r.get("discovery_method")),
                blankToNull(r.get("source_url")), blankToNull(r.get("source_name")),
                Optional.ofNullable(blankToNull(r.get("status"))).orElse("VERIFIED"),
                String.join(" ", r.getOrDefault("name", ""), r.getOrDefault("subtitle", ""), r.getOrDefault("clue", ""),
                        r.getOrDefault("description", "")).toLowerCase(Locale.ROOT));
    }

    private List<Map<String, String>> read(String file) throws IOException {
        var in = Catalog.class.getResourceAsStream("/seed/" + file);
        if (in == null) throw new IOException("Missing seed file " + file);
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return CsvParser.parse(reader);
        }
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private static Double parseDouble(String s) {
        try { return s == null || s.isBlank() ? null : Double.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        if (t.length() == 7) t = t + "-01";
        if (t.length() == 4) t = t + "-01-01";
        try { return LocalDate.parse(t); } catch (Exception e) { return null; }
    }

    // ---- queries ----

    public int mentions(String id) { return mentions.getOrDefault(id, 0); }

    public List<Entry> entries() { return Collections.unmodifiableList(entries); }

    public Optional<Entry> entry(String id) { return Optional.ofNullable(byId.get(id)); }

    public List<Prompt> prompts() { return List.copyOf(promptsById.values()); }

    public Optional<Prompt> prompt(String id) { return Optional.ofNullable(promptsById.get(id)); }

    /** Ids of every entry that is the answer to at least one prompt (the collectable set). */
    public Set<String> answerableIds() {
        HashSet<String> ids = new HashSet<>();
        for (Prompt p : promptsById.values()) for (Entry e : p.pool()) ids.add(e.id());
        return ids;
    }

    public synchronized Map<String, Integer> prior(LocalDate day) {
        if (priorCache.size() > 64) priorCache.clear();
        return priorCache.computeIfAbsent(day, d -> FamiliarityPrior.scores(entries, mentions, d));
    }
}
