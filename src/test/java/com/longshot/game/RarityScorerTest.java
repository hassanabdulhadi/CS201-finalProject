package com.longshot.game;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Prompt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class RarityScorerTest {

    static Catalog catalog;
    static final RarityScorer scorer = new RarityScorer();
    static final LocalDate DAY = LocalDate.of(2026, 12, 9);

    @BeforeAll
    static void load() { catalog = new Catalog(); }

    @Test
    void tierBandsUseFloorLookup() {
        assertThat(RarityScorer.tierFor(0.0)).isEqualTo(Tier.LONG_SHOT);
        assertThat(RarityScorer.tierFor(0.24)).isEqualTo(Tier.LONG_SHOT);
        assertThat(RarityScorer.tierFor(0.25)).isEqualTo(Tier.OBSCURE);
        assertThat(RarityScorer.tierFor(0.6)).isEqualTo(Tier.SHARP);
        assertThat(RarityScorer.tierFor(1.0)).isEqualTo(Tier.SOLID);
        assertThat(RarityScorer.tierFor(2.0)).isEqualTo(Tier.COMMON);
        assertThat(RarityScorer.tierFor(9.0)).isEqualTo(Tier.OBVIOUS);
        assertThat(Tier.OBVIOUS.points()).isEqualTo(10);
        assertThat(Tier.LONG_SHOT.points()).isEqualTo(100);
    }

    @Test
    void rarerPriorScoresAtLeastAsManyPoints() {
        Prompt p = catalog.prompt("kunshan").orElseThrow();
        Map<String, Integer> prior = catalog.prior(DAY);
        List<RarityScorer.Scored> all = new ArrayList<>(scorer.scorePool(p, prior, Map.of()).values());
        all.sort(Comparator.comparingInt(RarityScorer.Scored::priorScore));
        for (int i = 1; i < all.size(); i++) {
            assertThat(all.get(i).points()).isGreaterThanOrEqualTo(all.get(i - 1).points());
        }
    }

    @Test
    void crowdPopularityMakesAnAnswerObvious() {
        Prompt p = catalog.prompt("campus").orElseThrow();
        Map<String, Integer> prior = catalog.prior(DAY);
        String target = p.pool().get(p.size() - 1).id();
        int before = scorer.score(p, target, prior, Map.of()).points();
        int after = scorer.score(p, target, prior, Map.of(target, 200L)).points();
        assertThat(after).isEqualTo(Tier.OBVIOUS.points());
        assertThat(after).isLessThanOrEqualTo(before);
        // and everything else got rarer
        String other = p.pool().get(0).id();
        assertThat(scorer.score(p, other, prior, Map.of(target, 200L)).points())
                .isGreaterThanOrEqualTo(scorer.score(p, other, prior, Map.of()).points());
    }

    @Test
    void aFewAnswersCannotFlipATierAtOnce() {
        Prompt p = catalog.prompt("fac-any").orElseThrow();
        Map<String, Integer> prior = catalog.prior(DAY);
        String id = p.pool().get(5).id();
        int base = scorer.score(p, id, prior, Map.of()).points();
        int oneVote = scorer.score(p, id, prior, Map.of(id, 1L)).points();
        assertThat(base - oneVote).isLessThanOrEqualTo(40);
    }

    @Test
    void printDistributionAndCheckEveryPromptHasRangeOfTiers() {
        Map<String, Integer> prior = catalog.prior(DAY);
        for (Prompt p : catalog.prompts()) {
            EnumMap<Tier, List<RarityScorer.Scored>> byTier = scorer.byTier(scorer.scorePool(p, prior, Map.of()).values());
            StringBuilder sb = new StringBuilder(String.format("%-13s n=%3d ", p.id(), p.size()));
            byTier.forEach((t, l) -> sb.append(t.points()).append(':').append(l.size()).append(' '));
            System.out.println(sb);
            assertThat(byTier.keySet()).as(p.id()).doesNotContain(Tier.MISS);
        }
    }
}
