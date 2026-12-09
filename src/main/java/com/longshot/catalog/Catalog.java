package com.longshot.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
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
 *   <li>{@code points} - {@link HashMap} prompt id to (answer id to fixed points), loaded from {@code answer_points.csv}.
 *       Startup fails if any answer of any prompt has no points.</li>
 * </ul>
 */
@Component
public class Catalog {

    private static final Logger log = LoggerFactory.getLogger(Catalog.class);
    private static final Set<Integer> VALID_POINTS = Set.of(10, 20, 40, 60, 80, 100);

    public static final List<String> CONTENT_FILES = List.of("professors.csv", "labs.csv", "campus_locations.csv",
            "facilities.csv", "sports.csv", "clubs.csv", "kunshan_discoveries.csv", "events.csv",
            "academic_programs.csv", "history.csv", "student_projects.csv");

    private final ArrayList<Entry> entries = new ArrayList<>();
    private final HashMap<String, Entry> byId = new HashMap<>();
    private final LinkedHashMap<String, Prompt> promptsById = new LinkedHashMap<>();
    private final HashMap<String, List<String>> aliases = new HashMap<>();
    /** prompt id -> (answer id -> fixed points), from answer_points.csv. */
    private final HashMap<String, HashMap<String, Integer>> points = new HashMap<>();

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
        for (Map<String, String> r : read("answer_points.csv")) {
            int pts = Integer.parseInt(r.get("points").trim());
            if (!VALID_POINTS.contains(pts)) {
                throw new IllegalStateException("answer_points.csv: invalid points " + pts + " for " + r.get("answer_id"));
            }
            points.computeIfAbsent(r.get("prompt_id").trim(), k -> new HashMap<>()).put(r.get("answer_id").trim(), pts);
        }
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
        for (String promptId : points.keySet()) {
            if (!promptsById.containsKey(promptId)) throw new IllegalStateException("answer_points.csv refers to unknown prompt " + promptId);
        }
        log.info("Catalog: {} entries, {} prompts", entries.size(), promptsById.size());
        promptsById.values().forEach(p -> log.debug("  {} -> {} answers, {} keys", p.id(), p.size(), p.index().keyCount()));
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
        String id = r.get("id").trim();
        Map<String, Integer> pts = points.getOrDefault(id, new HashMap<>());
        for (Entry e : pool) {
            if (!pts.containsKey(e.id())) throw new IllegalStateException("answer_points.csv has no points for " + id + " / " + e.id());
        }
        if (pts.size() != pool.size()) {
            throw new IllegalStateException("answer_points.csv lists answers that are not in prompt " + id);
        }
        return new Prompt(id, r.get("text").trim(), r.getOrDefault("topic", "").trim(), pool,
                AnswerIndex.build(pool, aliases), pts);
    }

    private static Entry toEntry(Map<String, String> r) {
        String id = r.getOrDefault("id", "").trim();
        if (id.isEmpty()) return null;
        return new Entry(id, Category.valueOf(r.get("category").trim()), r.get("name").trim(), blankToNull(r.get("subtitle")),
                blankToNull(r.get("scarcity_group")), blankToNull(r.get("source_url")), blankToNull(r.get("source_name")),
                Optional.ofNullable(blankToNull(r.get("status"))).orElse("VERIFIED"));
    }

    private List<Map<String, String>> read(String file) throws IOException {
        var in = Catalog.class.getResourceAsStream("/seed/" + file);
        if (in == null) throw new IOException("Missing seed file " + file);
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return CsvParser.parse(reader);
        }
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    // ---- queries ----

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
}
