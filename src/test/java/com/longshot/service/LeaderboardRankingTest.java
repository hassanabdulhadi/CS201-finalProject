package com.longshot.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

class LeaderboardRankingTest {

    @Test
    void treeSetOrdersByScoreThenNameAndGivesRank() {
        TreeSet<LeaderboardService.Row> set = new TreeSet<>(LeaderboardService.RANKING);
        LeaderboardService.Row zoe = new LeaderboardService.Row(1, "zoe", 300);
        LeaderboardService.Row amy = new LeaderboardService.Row(2, "amy", 300);
        LeaderboardService.Row bo = new LeaderboardService.Row(3, "bo", 500);
        LeaderboardService.Row cy = new LeaderboardService.Row(4, "cy", 100);
        set.addAll(List.of(zoe, amy, bo, cy));
        assertThat(set).containsExactly(bo, amy, zoe, cy);
        assertThat(set.headSet(zoe).size() + 1).isEqualTo(3);
        // same name and score but different players are both kept
        set.add(new LeaderboardService.Row(5, "cy", 100));
        assertThat(set).hasSize(5);
    }
}
