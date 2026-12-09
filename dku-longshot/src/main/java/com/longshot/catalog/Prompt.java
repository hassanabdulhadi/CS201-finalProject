package com.longshot.catalog;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A daily prompt such as "Name a DKU research lab".
 * <ul>
 *   <li>{@code pool} - an {@link java.util.ArrayList} of its answers (CSV order, O(1) access by index for the UI).</li>
 *   <li>{@code index} - an {@link AnswerIndex} for typed lookups.</li>
 *   <li>{@code points} - a {@link HashMap} answer id to its fixed points for this prompt (from {@code answer_points.csv}),
 *       so scoring an answer is one O(1) lookup.</li>
 * </ul>
 */
public final class Prompt {

    private final String id;
    private final String text;
    private final String topic;
    private final List<Entry> pool;
    private final AnswerIndex index;
    private final HashMap<String, Integer> points;

    public Prompt(String id, String text, String topic, List<Entry> pool, AnswerIndex index, Map<String, Integer> points) {
        this.id = id;
        this.text = text;
        this.topic = topic;
        this.pool = pool;
        this.index = index;
        this.points = new HashMap<>(points);
    }

    public String id() { return id; }
    public String text() { return text; }
    public String topic() { return topic; }
    public List<Entry> pool() { return Collections.unmodifiableList(pool); }
    public int size() { return pool.size(); }

    public Optional<AnswerIndex.Match> match(String typed) { return index.lookup(typed); }

    public AnswerIndex index() { return index; }

    /** Fixed points of an answer to this prompt (10, 20, 40, 60, 80 or 100). */
    public int points(String entryId) {
        Integer p = points.get(entryId);
        if (p == null) throw new IllegalArgumentException(entryId + " is not an answer to " + id);
        return p;
    }

    @Override
    public String toString() { return id + " (" + pool.size() + " answers)"; }
}
