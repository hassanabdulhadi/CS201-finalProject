package com.longshot.game;

import com.longshot.catalog.Entry;
import com.longshot.catalog.Prompt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;

/** An answer to a prompt together with its fixed tier (points come from {@code answer_points.csv}). */
public record RatedAnswer(Entry entry, Tier tier) {

    public int points() { return tier.points(); }

    /** Every answer of a prompt with its tier, in pool (CSV) order. */
    public static List<RatedAnswer> of(Prompt prompt) {
        List<RatedAnswer> out = new ArrayList<>(prompt.size());
        for (Entry e : prompt.pool()) out.add(new RatedAnswer(e, Tier.fromPoints(prompt.points(e.id()))));
        return out;
    }

    /** Answers grouped by tier. {@link EnumMap} keeps tier order (most obvious first); lists keep pool order. */
    public static EnumMap<Tier, List<RatedAnswer>> byTier(Collection<RatedAnswer> answers) {
        EnumMap<Tier, List<RatedAnswer>> m = new EnumMap<>(Tier.class);
        for (RatedAnswer a : answers) m.computeIfAbsent(a.tier(), t -> new ArrayList<>()).add(a);
        return m;
    }

    /** Short text shown after answering. */
    public String explanation() {
        return entry.name() + " is a " + tier.label() + " answer to this prompt: " + tier.points() + " points.";
    }
}
