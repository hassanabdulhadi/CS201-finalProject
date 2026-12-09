package com.longshot.structures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Keeps the best K items of a stream in a min-heap ({@link PriorityQueue}): O(n log K) instead of sorting all n.
 * The heap root is the weakest of the current top K, so a better item replaces it with poll + offer (O(log K) each).
 */
public final class TopK<T> {

    private final int k;
    private final Comparator<T> better;
    private final PriorityQueue<T> heap;

    /** @param better comparator where a greater value means a better (higher-ranked) item */
    public TopK(int k, Comparator<T> better) {
        this.k = k;
        this.better = better;
        this.heap = new PriorityQueue<>(Math.max(1, k), better);
    }

    public void offer(T item) {
        if (k <= 0) return;
        if (heap.size() < k) {
            heap.offer(item);
        } else if (better.compare(item, heap.peek()) > 0) {
            heap.poll();
            heap.offer(item);
        }
    }

    /** Items from best to worst. O(K log K). */
    public List<T> result() {
        List<T> out = new ArrayList<>(heap);
        out.sort(better.reversed());
        return out;
    }
}
