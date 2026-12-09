package com.longshot.catalog;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerIndexTest {

    static Catalog catalog;

    @BeforeAll
    static void load() { catalog = new Catalog(); }

    private static Optional<String> match(String promptId, String typed) {
        return catalog.prompt(promptId).orElseThrow().match(typed).map(AnswerIndex.Match::entryId);
    }

    @Test
    void catalogLoadsAllContentAndPrompts() {
        assertThat(catalog.entries()).hasSize(447);
        assertThat(catalog.prompts()).hasSizeGreaterThanOrEqualTo(20);
        catalog.prompts().forEach(p -> assertThat(p.size()).as(p.id()).isGreaterThanOrEqualTo(5));
        assertThat(catalog.prompt("fac-any").orElseThrow().size()).isEqualTo(240);
    }

    @Test
    void exactMatchIgnoresCasePunctuationAndSpacing() {
        assertThat(match("kunshan", "zhouzhuang ancient town")).contains("ks-zhouzhuang-ancient-town");
        assertThat(match("kunshan", "  ZHOUZHUANG-Ancient   Town!! ")).contains("ks-zhouzhuang-ancient-town");
        assertThat(match("holiday", "qingming")).contains("event-qing-ming-2027");
        assertThat(match("tradition", "DKU Arts and Music Festival")).contains("event-dku-arts-music-festival");
    }

    @Test
    void generatedAliasesAreAccepted() {
        assertThat(match("kunshan", "Zhouzhuang")).contains("ks-zhouzhuang-ancient-town");   // suffix dropped
        assertThat(match("kunshan", "Bund")).contains("ks-the-bund");                       // "The" dropped
        assertThat(match("sport-club", "HEMA")).contains("sport-historical-european-martial-arts-hema");                     // acronym in brackets
        assertThat(match("sport-club", "women's football")).isPresent();                    // (W) expanded
        assertThat(match("lab-dnas", "SMIIP")).isPresent();
        assertThat(match("kunshan", "周庄")).contains("ks-zhouzhuang-ancient-town");          // aliases.csv
    }

    @Test
    void personNamesWorkInEitherOrder() {
        Entry prof = catalog.prompt("fac-any").orElseThrow().pool().get(0);
        String[] parts = prof.name().split("\\s+");
        String reversed = parts[parts.length - 1] + " " + parts[0];
        assertThat(match("fac-any", prof.name())).contains(prof.id());
        assertThat(match("fac-any", reversed)).contains(prof.id());
    }

    @Test
    void naturalClubPhrasingsAreAccepted() {
        // reported by a player: "volleyball club" was refused
        for (String typed : List.of("volleyball club", "Volleyball", "DKU volleyball club", "dku volleyball",
                "the volleyball team", "Volleyball Club!", "women's volleyball club", "mens volleyball team")) {
            assertThat(catalog.prompt("sport-club").orElseThrow().match(typed)).as(typed).isPresent();
        }
        assertThat(match("sport-club", "Tennis Club")).contains("sport-tennis");
        assertThat(match("sport-club", "DKU Judo team")).contains("sport-judo");
        assertThat(match("sport-club", "climbing")).contains("sport-climbing-club");
        assertThat(match("club", "Model UN club")).contains("club-dku-model-united-nations"); // aliases.csv
        assertThat(match("club", "Model United Nations")).isPresent();
    }

    @Test
    void wordsInAnyOrderAndUnimportantWordsLeftOut() {
        // reported by a player: "climbing wall" / "wall climbing" were refused for "Indoor Climbing Wall"
        for (String typed : List.of("climbing wall", "wall climbing", "Climbing Wall!", "rock climbing wall", "climb wall", "climing wall")) {
            assertThat(match("facility", typed)).as(typed).contains("fac-indoor-climbing-wall");
        }
        assertThat(name("facility", "tennis courts")).contains("Outdoor Tennis Courts");
        assertThat(name("facility", "basketball court")).contains("Primary Basketball Court");
        assertThat(name("facility", "pool")).contains("Swimming Pool");
        assertThat(name("facility", "gym")).contains("Multipurpose Gymnasium");
        assertThat(name("facility", "soccer field")).contains("Football Field");
        assertThat(name("facility", "ping pong")).contains("Table Tennis Tables");
        assertThat(name("facility", "pickle ball")).contains("Outdoor Pickleball Courts");
        assertThat(name("campus", "admin building")).contains("Administration Building");
        assertThat(name("campus", "family mart")).contains("Campus FamilyMart");
        assertThat(name("kunshan", "forest park")).contains("Kunshan Forest Park");
        assertThat(name("kunshan", "bird market")).contains("Kunshan Bird and Flower Market");
        assertThat(name("holiday", "qingming festival")).contains("Qing Ming 2027");
        assertThat(name("lab-any", "global health center")).contains("Global Health Research Center");
        assertThat(name("lab-any", "zu chongzhi")).contains("Zu Chongzhi Center");
        assertThat(name("program", "msc global health")).contains("Master of Science in Global Health");
        assertThat(name("sport-club", "mens basketball")).contains("DKU Basketball (M)");
        assertThat(name("sport-club", "horse riding")).contains("DKU Equestrian");
    }

    @Test
    void wordMatchingStillRefusesVagueAnswers() {
        for (String typed : List.of("court", "track", "studio", "tennis", "wall", "field", "Hogwarts climbing")) {
            assertThat(match("facility", typed)).as(typed).isEmpty();
        }
        for (String typed : List.of("museum", "temple", "park", "lake", "suzhou", "Eiffel Tower")) {
            assertThat(match("kunshan", typed)).as(typed).isEmpty();
        }
        assertThat(match("lab-any", "lab")).isEmpty();
        assertThat(match("lab-any", "research center")).isEmpty();
        assertThat(match("tradition", "festival")).isEmpty();
        assertThat(match("tradition", "sculpture")).isEmpty(); // no typo-match onto "Culture Carnival"
        assertThat(match("sport-club", "dance")).isEmpty();   // Chinese Dance or Street Dance?
    }

    @Test
    void facultyNeedTheFamilyName() {
        assertThat(name("fac-any", "Bacon")).contains("Benjamin Bacon");
        assertThat(name("fac-any", "Prof. Bacon")).contains("Benjamin Bacon");
        assertThat(name("fac-any", "Max Amici")).contains("Maximiliano Amici");
        assertThat(name("fac-any", "Eric Chen")).contains("Chia-Chien (Eric) Chen");
        assertThat(name("fac-any", "Kent Cao")).contains("Yecheng (Kent) Cao");
        assertThat(match("fac-any", "Benjamin")).isEmpty(); // a first name alone is not enough
        assertThat(match("fac-any", "Chen")).isEmpty();     // many people share it
        assertThat(match("fac-any", "Davies")).isEmpty();   // Joseph or Laura?
    }

    private static Optional<String> name(String promptId, String typed) {
        Prompt p = catalog.prompt(promptId).orElseThrow();
        return p.match(typed).map(m -> p.pool().stream().filter(e -> e.id().equals(m.entryId())).findFirst().orElseThrow().name());
    }

    @Test
    void ambiguousAnswerListsEveryCandidate() {
        AnswerIndex.Match m = catalog.prompt("sport-club").orElseThrow().match("Basketball").orElseThrow();
        assertThat(m.candidates()).containsExactlyInAnyOrder("sport-basketball-m", "sport-basketball-w");
        assertThat(match("sport-club", "Men's Basketball")).contains("sport-basketball-m");
        assertThat(match("sport-club", "women's basketball club")).contains("sport-basketball-w");
    }

    @Test
    void smallTyposAreForgivenButWrongAnswersAreNot() {
        Optional<AnswerIndex.Match> m = catalog.prompt("kunshan").orElseThrow().match("Zhouzuang Ancient Town");
        assertThat(m).isPresent();
        assertThat(m.get().fuzzy()).isTrue();
        assertThat(match("kunshan", "Eiffel Tower")).isEmpty();
        assertThat(match("kunshan", "")).isEmpty();
    }

    @Test
    void lookupUsesSortedKeysForBinarySearch() {
        AnswerIndex idx = catalog.prompt("campus").orElseThrow().index();
        List<String> keys = idx.keys();
        for (int i = 1; i < keys.size(); i++) {
            assertThat(keys.get(i - 1).compareTo(keys.get(i))).isNegative();
        }
        String someKey = keys.get(keys.size() / 2);
        assertThat(Collections.binarySearch(keys, someKey)).isGreaterThanOrEqualTo(0);
    }

    @Test
    void indexBuildsFromAnyPool() {
        Entry e = new Entry("x1", Category.LAB_CENTER, "The Example Lab", null, "g", null, null, null, false, null, "QUIZ", null, null, "VERIFIED", "the example lab");
        AnswerIndex idx = AnswerIndex.build(List.of(e), Map.of());
        assertThat(idx.lookup("example")).isPresent();
        assertThat(idx.lookup("example lab")).isPresent();
        assertThat(TextNormalizer.editDistance("kitten", "sitting", 5)).isEqualTo(3);
    }
}
