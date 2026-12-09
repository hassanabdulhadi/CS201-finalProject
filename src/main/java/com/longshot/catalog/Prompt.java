package com.longshot.catalog;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A daily prompt such as "Name a DKU research lab". Its answer pool is an {@link java.util.ArrayList}
 * (iteration order = CSV order, O(1) access by index for the UI) plus an {@link AnswerIndex} for typed lookups.
 */
public final class Prompt {

    private final String id;
    private final String text;
    private final String topic;
    private final List<Entry> pool;
    private final AnswerIndex index;

    public Prompt(String id, String text, String topic, List<Entry> pool, AnswerIndex index) {
        this.id = id;
        this.text = text;
        this.topic = topic;
        this.pool = pool;
        this.index = index;
    }

    public String id() { return id; }
    public String text() { return text; }
    public String topic() { return topic; }
    public List<Entry> pool() { return Collections.unmodifiableList(pool); }
    public int size() { return pool.size(); }

    public Optional<AnswerIndex.Match> match(String typed) { return index.lookup(typed); }

    public AnswerIndex index() { return index; }

    @Override
    public String toString() { return id + " (" + pool.size() + " answers)"; }
}
