package com.longshot.structures;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StructuresTest {

    @Test
    void topKKeepsTheBestInOrder() {
        TopK<Integer> top = new TopK<>(3, Comparator.<Integer>naturalOrder());
        for (int v : new int[]{5, 1, 9, 7, 3, 9, 2}) top.offer(v);
        assertThat(top.result()).containsExactly(9, 9, 7);
        TopK<Integer> none = new TopK<>(0, Comparator.<Integer>naturalOrder());
        none.offer(1);
        assertThat(none.result()).isEmpty();
    }

    @Test
    void guessHistoryIsALifoStackWithCapacity() {
        GuessHistory h = new GuessHistory(3);
        h.push("a");
        h.push("b");
        h.push("c");
        h.push("d"); // "a" falls off the bottom
        assertThat(h.newestFirst()).containsExactly("d", "c", "b");
        assertThat(h.peek()).isEqualTo("d");
        assertThat(h.pop()).isEqualTo("d");
        assertThat(h.size()).isEqualTo(2);
        h.clear();
        assertThat(h.pop()).isNull();
    }

    @Test
    void recentFeedIsBoundedNewestFirst() {
        RecentFeed<String> f = new RecentFeed<>(2);
        f.add("old");
        f.add("mid");
        f.add("new");
        assertThat(f.newestFirst()).containsExactly("new", "mid");
        RecentFeed<String> g = new RecentFeed<>(2);
        for (String s : List.of("n1", "n2", "n3")) g.addOlder(s);
        assertThat(g.newestFirst()).containsExactly("n1", "n2");
    }
}
