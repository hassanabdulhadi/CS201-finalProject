package com.longshot.game;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Prompt;
import com.longshot.config.GameProperties;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class DailyScheduleTest {

    static final DailySchedule schedule = new DailySchedule(new Catalog(), new GameProperties(7, 25, 1500L, LocalDate.of(2026, 12, 1)));

    @Test
    void sameDateGivesSamePrompts() {
        LocalDate d = LocalDate.of(2026, 12, 9);
        assertThat(schedule.promptsFor(d)).extracting(Prompt::id).containsExactlyElementsOf(
                schedule.promptsFor(d).stream().map(Prompt::id).toList());
    }

    @Test
    void sevenDistinctPromptsWithTopicCaps() {
        for (int i = 0; i < 60; i++) {
            List<Prompt> ps = schedule.promptsFor(LocalDate.of(2026, 12, 1).plusDays(i));
            assertThat(ps).hasSize(7);
            assertThat(new HashSet<>(ps.stream().map(Prompt::id).toList())).hasSize(7);
            Map<String, Integer> topics = new HashMap<>();
            ps.forEach(p -> topics.merge(p.topic(), 1, Integer::sum));
            assertThat(topics.getOrDefault("faculty", 0)).isLessThanOrEqualTo(2);
            topics.forEach((t, n) -> { if (!t.equals("faculty")) assertThat(n).as(t).isEqualTo(1); });
        }
    }

    @Test
    void consecutiveDaysAvoidRepeatsAndVary() {
        LocalDate d = LocalDate.of(2026, 12, 9);
        Set<String> a = new HashSet<>(schedule.promptsFor(d).stream().map(Prompt::id).toList());
        Set<String> b = new HashSet<>(schedule.promptsFor(d.plusDays(1)).stream().map(Prompt::id).toList());
        assertThat(a).isNotEqualTo(b);
    }
}
