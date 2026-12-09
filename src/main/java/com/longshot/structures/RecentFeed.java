package com.longshot.structures;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Bounded "recent finds" feed backed by a {@link LinkedList}: {@code addFirst} for the newest item and
 * {@code removeLast} to drop the oldest are both O(1), which is exactly the access pattern of a feed.
 */
public final class RecentFeed<T> {

    private final LinkedList<T> items = new LinkedList<>();
    private final int capacity;

    public RecentFeed(int capacity) { this.capacity = capacity; }

    public void add(T item) {
        items.addFirst(item);
        if (items.size() > capacity) items.removeLast();
    }

    /** Adds an item at the old end (used when replaying history newest-first). Ignored when full. */
    public void addOlder(T item) {
        if (items.size() < capacity) items.addLast(item);
    }

    public List<T> newestFirst() { return new ArrayList<>(items); }

    public int size() { return items.size(); }
}
