package com.longshot.service;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Category;
import com.longshot.catalog.Entry;
import com.longshot.game.Tier;
import com.longshot.model.DiveEntry;
import com.longshot.repository.DiveEntryRepository;
import com.longshot.structures.RecentFeed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * "My Long Shots": every distinct DKU answer a player has found (daily and practice runs).
 * <ul>
 *   <li>{@code owned} - {@link HashSet} of entry ids: O(1) "have I found this?" checks, no duplicates.</li>
 *   <li>{@code found} - {@link LinkedHashMap} id to best result, newest first.</li>
 *   <li>{@code recent} - {@link RecentFeed} ({@link LinkedList}) of the last 8 finds.</li>
 *   <li>{@code progress} - {@link EnumMap} category to [found, total].</li>
 * </ul>
 */
@Service
public class CollectionService {

    public record Found(Entry entry, Tier bestTier, int bestPoints, int times, LocalDate lastDay, Instant lastAt) { }

    public record Collection(Set<String> owned, Map<String, Found> found, List<Found> recent,
                             EnumMap<Category, int[]> progress, int total, int longShots) {
        public int distinct() { return owned.size(); }
    }

    private final DiveEntryRepository dives;
    private final Catalog catalog;

    public CollectionService(DiveEntryRepository dives, Catalog catalog) {
        this.dives = dives;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public Collection collection(long playerId) {
        HashSet<String> owned = new HashSet<>();
        LinkedHashMap<String, Found> found = new LinkedHashMap<>();
        RecentFeed<Found> recent = new RecentFeed<>(8);
        int longShots = 0;
        for (DiveEntry d : dives.findByPlayerIdAndAnswerIdIsNotNullOrderByFinishedAtDesc(playerId)) { // newest first
            Optional<Entry> e = catalog.entry(d.getAnswerId());
            if (e.isEmpty()) continue;
            if (d.getTier() == Tier.LONG_SHOT) longShots++;
            Found prev = found.get(d.getAnswerId());
            if (prev == null) {
                owned.add(d.getAnswerId());
                Found f = new Found(e.get(), d.getTier(), d.getPoints(), 1, d.getGameDay(), d.getFinishedAt());
                found.put(d.getAnswerId(), f);
            } else {
                boolean better = d.getPoints() > prev.bestPoints();
                found.put(d.getAnswerId(), new Found(prev.entry(), better ? d.getTier() : prev.bestTier(),
                        Math.max(prev.bestPoints(), d.getPoints()), prev.times() + 1, prev.lastDay(), prev.lastAt()));
            }
        }
        found.values().forEach(recent::addOlder); // map is newest first, so append at the old end

        EnumMap<Category, int[]> progress = new EnumMap<>(Category.class);
        Set<String> answerable = catalog.answerableIds();
        for (String id : answerable) {
            Entry e = catalog.entry(id).orElseThrow();
            int[] p = progress.computeIfAbsent(e.category(), c -> new int[2]);
            p[1]++;
            if (owned.contains(id)) p[0]++;
        }
        return new Collection(owned, found, recent.newestFirst(), progress, answerable.size(), longShots);
    }
}
