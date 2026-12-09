package com.longshot.game;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Entry;
import com.longshot.catalog.Prompt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The fixed points in answer_points.csv. */
class AnswerPointsTest {

    static Catalog catalog;

    @BeforeAll
    static void load() { catalog = new Catalog(); }

    @Test
    void everyAnswerOfEveryPromptHasValidPoints() {
        Set<Integer> valid = Set.of(10, 20, 40, 60, 80, 100);
        int pairs = 0;
        for (Prompt p : catalog.prompts()) {
            for (Entry e : p.pool()) {
                assertThat(valid).as(p.id() + " / " + e.id()).contains(p.points(e.id()));
                pairs++;
            }
        }
        assertThat(pairs).isEqualTo(778);
    }

    @Test
    void knownValues() {
        Prompt facility = catalog.prompt("facility").orElseThrow();
        assertThat(facility.points("fac-indoor-climbing-wall")).isEqualTo(40);
        assertThat(catalog.prompt("fac-any").orElseThrow().points("prof-benjamin-bacon")).isEqualTo(60);
        assertThat(catalog.prompt("sport-club").orElseThrow().points("sport-climbing-club")).isEqualTo(100);
        assertThatThrownBy(() -> facility.points("prof-benjamin-bacon")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pointsMapToTiers() {
        assertThat(Tier.fromPoints(10)).isEqualTo(Tier.OBVIOUS);
        assertThat(Tier.fromPoints(40)).isEqualTo(Tier.SOLID);
        assertThat(Tier.fromPoints(100)).isEqualTo(Tier.LONG_SHOT);
        assertThatThrownBy(() -> Tier.fromPoints(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Tier.fromPoints(50)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void answersGroupByTierInTierOrder() {
        Prompt p = catalog.prompt("kunshan").orElseThrow();
        List<RatedAnswer> rated = RatedAnswer.of(p);
        assertThat(rated).hasSize(p.size());
        EnumMap<Tier, List<RatedAnswer>> byTier = RatedAnswer.byTier(rated);
        assertThat(byTier.values().stream().mapToInt(List::size).sum()).isEqualTo(p.size());
        List<Tier> order = List.copyOf(byTier.keySet());
        for (int i = 1; i < order.size(); i++) assertThat(order.get(i).points()).isGreaterThan(order.get(i - 1).points());
        byTier.forEach((t, list) -> list.forEach(a -> assertThat(p.points(a.entry().id())).isEqualTo(t.points())));
    }

    @Test
    void tierDistributionPerPrompt() {
        for (Prompt p : catalog.prompts()) {
            StringBuilder line = new StringBuilder(String.format("%-13s n=%3d ", p.id(), p.size()));
            RatedAnswer.byTier(RatedAnswer.of(p)).forEach((t, list) -> line.append(t.points()).append(':').append(list.size()).append(' '));
            System.out.println(line);
        }
    }
}
