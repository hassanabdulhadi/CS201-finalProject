package com.longshot.game;

import com.longshot.catalog.Entry;
import com.longshot.catalog.Prompt;
import com.longshot.model.Player;
import com.longshot.repository.DiveEntryRepository;
import com.longshot.repository.PlayerRepository;
import com.longshot.service.CollectionService;
import com.longshot.service.LeaderboardService;
import com.longshot.service.PlayerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class DiveServiceTest {

    static final Instant NOON = LocalDate.of(2026, 12, 9).atTime(12, 0).atZone(GameClock.ZONE).toInstant();

    @Autowired DiveService dive;
    @Autowired DailySchedule schedule;
    @Autowired PlayerService players;
    @Autowired PlayerRepository playerRepo;
    @Autowired DiveEntryRepository dives;
    @Autowired GameClock clock;
    @Autowired LeaderboardService leaderboard;
    @Autowired CollectionService collection;
    @Autowired com.longshot.catalog.Catalog catalog;

    LocalDate today;

    @BeforeEach
    void setUp() {
        dives.deleteAll();
        playerRepo.deleteAll();
        at(NOON);
        today = clock.today();
    }

    @AfterEach
    void tearDown() { clock.reset(); }

    void at(Instant i) { clock.setClock(Clock.fixed(i, GameClock.ZONE)); }

    Player newPlayer(String name) { return players.register(name, name, "password123"); }

    /** The answers of a prompt ordered from most obvious (fewest points) to rarest. */
    List<Entry> obviousToRare(Prompt p) {
        List<RatedAnswer> s = new ArrayList<>(dive.reveal(p));
        s.sort(Comparator.comparingInt(RatedAnswer::points));
        return s.stream().map(RatedAnswer::entry).toList();
    }

    int spread(Prompt p) {
        IntSummaryStatistics st = dive.reveal(p).stream().mapToInt(RatedAnswer::points).summaryStatistics();
        return st.getMax() - st.getMin();
    }

    @Test
    void twoPlayersSamePromptDifferentAnswersGetDifferentScores() {
        Player a = newPlayer("alice");
        Player b = newPlayer("bob");
        List<Prompt> ps = schedule.promptsFor(today);
        int k = 0;
        while (k < ps.size() && spread(ps.get(k)) == 0) k++;
        assertThat(k).as("a prompt with more than one tier today").isLessThan(ps.size());
        // play the earlier prompts so prompt k can start (prompts are played in order)
        for (int i = 0; i < k; i++) {
            for (Player pl : List.of(a, b)) {
                dive.start(pl.getId(), RunKey.daily(today), i);
                dive.guess(pl.getId(), RunKey.daily(today), i, ps.get(i).pool().get(0).name());
            }
        }
        Prompt p = ps.get(k);
        List<Entry> order = obviousToRare(p);
        Entry obvious = order.get(0);
        Entry rare = order.get(order.size() - 1);

        dive.start(a.getId(), RunKey.daily(today), k);
        DiveService.GuessResult ra = dive.guess(a.getId(), RunKey.daily(today), k, obvious.name());
        dive.start(b.getId(), RunKey.daily(today), k);
        DiveService.GuessResult rb = dive.guess(b.getId(), RunKey.daily(today), k, rare.name());

        assertThat(ra.outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
        assertThat(rb.outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
        assertThat(rb.state().entry().getPoints()).isGreaterThan(ra.state().entry().getPoints());
        assertThat(rb.state().entry().getPoints()).isEqualTo(p.points(rare.id()));       // straight from answer_points.csv
        assertThat(rb.state().entry().getExplanation()).contains(rare.name()).contains("points");
    }

    @Test
    void wrongGuessesKeepThePromptOpenAndCorrectOneLocksIt() {
        Player a = newPlayer("carol");
        Prompt p = schedule.promptsFor(today).get(0);
        dive.start(a.getId(), RunKey.daily(today), 0);
        DiveService.GuessResult wrong = dive.guess(a.getId(), RunKey.daily(today), 0, "definitely not a DKU thing xyz");
        assertThat(wrong.outcome()).isEqualTo(DiveService.Outcome.NOT_FOUND);
        assertThat(wrong.state().status()).isEqualTo(DiveService.Status.ACTIVE);

        DiveService.GuessResult ok = dive.guess(a.getId(), RunKey.daily(today), 0, p.pool().get(0).name());
        assertThat(ok.outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
        assertThat(ok.state().entry().getWrongGuesses()).isEqualTo(1);
        // a second answer is not possible
        DiveService.GuessResult again = dive.guess(a.getId(), RunKey.daily(today), 0, p.pool().get(1).name());
        assertThat(again.message()).contains("already finished");
        assertThat(dive.state(a.getId(), RunKey.daily(today)).prompts().get(0).points()).isEqualTo(ok.state().entry().getPoints());
    }

    @Test
    void answersAfterTwentyFiveSecondsScoreZero() {
        Player a = newPlayer("dave");
        Prompt p = schedule.promptsFor(today).get(0);
        dive.start(a.getId(), RunKey.daily(today), 0);
        at(NOON.plusSeconds(24));
        assertThat(dive.state(a.getId(), RunKey.daily(today)).prompts().get(0).status()).isEqualTo(DiveService.Status.ACTIVE);
        at(NOON.plusSeconds(30));
        DiveService.GuessResult late = dive.guess(a.getId(), RunKey.daily(today), 0, p.pool().get(0).name());
        assertThat(late.outcome()).isEqualTo(DiveService.Outcome.TIME_UP);
        assertThat(late.state().entry().getPoints()).isZero();
        assertThat(late.state().entry().isTimedOut()).isTrue();
    }

    @Test
    void reloadingDoesNotResetTheTimer() {
        Player a = newPlayer("erin");
        dive.start(a.getId(), RunKey.daily(today), 0);
        at(NOON.plusSeconds(10));
        DiveService.PromptState again = dive.start(a.getId(), RunKey.daily(today), 0); // e.g. after a page reload
        assertThat(again.remainingMillis()).isEqualTo(15_000);
    }

    @Test
    void promptsMustBePlayedInOrder() {
        Player a = newPlayer("frank");
        assertThatThrownBy(() -> dive.start(a.getId(), RunKey.daily(today), 3)).isInstanceOf(GameException.class);
    }

    @Test
    void sameAnswerCannotBeUsedTwiceInOneRun() {
        Player a = newPlayer("gina");
        // pick the first day (from today on) whose prompts share an answer, e.g. two faculty prompts
        for (int d = 0; d < 60; d++) {
            List<Prompt> cand = schedule.promptsFor(today.plusDays(d));
            long faculty = cand.stream().filter(p -> p.topic().equals("faculty")).count();
            if (faculty == 2) {
                at(NOON.plus(Duration.ofDays(d)));
                today = clock.today();
                break;
            }
        }
        List<Prompt> ps = schedule.promptsFor(today);
        // find two prompts of today that share at least one answer
        for (int i = 0; i < ps.size(); i++) {
            for (int j = i + 1; j < ps.size(); j++) {
                Set<String> ids = new HashSet<>();
                ps.get(i).pool().forEach(e -> ids.add(e.id()));
                Optional<Entry> shared = ps.get(j).pool().stream().filter(e -> ids.contains(e.id())).findFirst();
                if (shared.isPresent()) {
                    for (int k = 0; k <= j; k++) {
                        dive.start(a.getId(), RunKey.daily(today), k);
                        String answer = (k == i || k == j) ? shared.get().name()
                                : ps.get(k).pool().stream().filter(e -> !e.id().equals(shared.get().id())).findFirst().orElseThrow().name();
                        DiveService.GuessResult r = dive.guess(a.getId(), RunKey.daily(today), k, answer);
                        if (k == j) {
                            assertThat(r.outcome()).isEqualTo(DiveService.Outcome.ALREADY_USED);
                            return;
                        }
                        assertThat(r.outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
                    }
                }
            }
        }
        throw new AssertionError("no day with overlapping prompts found in 60 days");
    }

    @Test
    void vagueAnswerCountsAsAnUnusedCandidate() {
        Player a = newPlayer("kim");
        // find a day with both "sport-club" and "club" prompts (both accept the volleyball clubs)
        int d = 0;
        for (; d < 400; d++) {
            List<String> ids = schedule.promptsFor(today.plusDays(d)).stream().map(Prompt::id).toList();
            if (ids.contains("sport-club") && ids.contains("club")) break;
        }
        assertThat(d).isLessThan(400);
        at(NOON.plus(Duration.ofDays(d)));
        today = clock.today();
        List<Prompt> ps = schedule.promptsFor(today);
        List<String> got = new ArrayList<>();
        for (int i = 0; i < ps.size(); i++) {
            dive.start(a.getId(), RunKey.daily(today), i);
            String pid = ps.get(i).id();
            String typed = (pid.equals("sport-club") || pid.equals("club")) ? "volleyball club" : null;
            if (typed == null) {
                typed = ps.get(i).pool().stream().filter(e -> !e.name().toLowerCase().contains("volleyball")).findFirst().orElseThrow().name();
            }
            DiveService.GuessResult r = dive.guess(a.getId(), RunKey.daily(today), i, typed);
            assertThat(r.outcome()).as(pid).isEqualTo(DiveService.Outcome.ACCEPTED);
            if (typed.equals("volleyball club")) got.add(r.state().entry().getAnswerId());
        }
        assertThat(got).containsExactlyInAnyOrder("sport-volleyball-m", "sport-volleyball-w");
    }

    @Test
    void onlyTodayCountsAndPastDaysArePractice() {
        Player a = newPlayer("hank");
        LocalDate yesterday = today.minusDays(1);
        assertThatThrownBy(() -> dive.start(a.getId(), RunKey.daily(yesterday), 0)).isInstanceOf(GameException.class);
        assertThatThrownBy(() -> dive.start(a.getId(), RunKey.practice(today), 0)).isInstanceOf(GameException.class);
        assertThatThrownBy(() -> dive.state(a.getId(), RunKey.practice(today.plusDays(1)))).isInstanceOf(GameException.class);

        Prompt p = schedule.promptsFor(yesterday).get(0);
        dive.start(a.getId(), RunKey.practice(yesterday), 0);
        dive.guess(a.getId(), RunKey.practice(yesterday), 0, p.pool().get(0).name());
        assertThat(leaderboard.board(LeaderboardService.Board.ALL_TIME, a.getId(), 10).top()).isEmpty();
        assertThat(collection.collection(a.getId()).distinct()).isEqualTo(1);

        dive.resetPractice(a.getId(), yesterday);
        assertThat(dive.state(a.getId(), RunKey.practice(yesterday)).started()).isFalse();
    }

    @Test
    void fullRunFinishesAndFeedsLeaderboardAndCollection() {
        Player a = newPlayer("ivy");
        Player b = newPlayer("jack");
        List<Prompt> ps = schedule.promptsFor(today);
        Set<String> used = new HashSet<>();
        for (int i = 0; i < ps.size(); i++) {
            dive.start(a.getId(), RunKey.daily(today), i);
            Entry pick = ps.get(i).pool().stream().filter(e -> !used.contains(e.id())).findFirst().orElseThrow();
            used.add(pick.id());
            assertThat(dive.guess(a.getId(), RunKey.daily(today), i, pick.name()).outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
        }
        DiveService.DiveState s = dive.state(a.getId(), RunKey.daily(today));
        assertThat(s.finished()).isTrue();
        assertThat(s.totalPoints()).isBetween(70, 700);
        assertThat(dive.shareText(s)).contains(s.totalPoints() + "/700");

        dive.start(b.getId(), RunKey.daily(today), 0);
        at(NOON.plusSeconds(40));
        dive.state(b.getId(), RunKey.daily(today)); // finalizes b's timed-out prompt

        LeaderboardService.Result r = leaderboard.board(LeaderboardService.Board.TODAY, b.getId(), 10);
        assertThat(r.top()).extracting(LeaderboardService.Row::name).containsExactly("ivy", "jack");
        assertThat(r.myRank()).isEqualTo(2);
        assertThat(collection.collection(a.getId()).distinct()).isEqualTo(7);
    }

    @Test
    void freePlayGivesUnlimitedRunsWithNewPrompts() {
        Player a = newPlayer("liam");
        RunKey first = dive.currentFreeRun(a.getId());
        assertThat(first.runNo()).isEqualTo(1);
        List<Prompt> firstPrompts = dive.state(a.getId(), first).prompts().stream().map(DiveService.PromptState::prompt).toList();
        // play the whole first run (letting each prompt time out is enough to finish it)
        for (int i = 0; i < 7; i++) {
            at(NOON.plusSeconds(i * 100L));
            dive.start(a.getId(), first, i);
            at(NOON.plusSeconds(i * 100L + 40));
            dive.state(a.getId(), first);
        }
        assertThat(dive.state(a.getId(), first).finished()).isTrue();

        // no waiting: a new run is available immediately, with a different set of prompts
        RunKey second = dive.currentFreeRun(a.getId());
        assertThat(second.runNo()).isEqualTo(2);
        List<Prompt> secondPrompts = dive.state(a.getId(), second).prompts().stream().map(DiveService.PromptState::prompt).toList();
        assertThat(secondPrompts).isNotEqualTo(firstPrompts);
        Prompt p = secondPrompts.get(0);
        dive.start(a.getId(), second, 0);
        assertThat(dive.guess(a.getId(), second, 0, p.pool().get(0).name()).outcome()).isEqualTo(DiveService.Outcome.ACCEPTED);
        // an unfinished run is resumed, not replaced
        assertThat(dive.currentFreeRun(a.getId())).isEqualTo(second);
        // free play goes on its own board, not on the daily ones
        assertThat(leaderboard.board(LeaderboardService.Board.FREE_BEST, a.getId(), 10).top()).hasSize(1);
        assertThat(leaderboard.board(LeaderboardService.Board.TODAY, a.getId(), 10).top()).isEmpty();
        // and the daily run is still separate and playable
        dive.start(a.getId(), RunKey.daily(today), 0);
    }

    @Test
    void freeRunPromptsAreStableAcrossReloads() {
        Player a = newPlayer("mia");
        RunKey r = RunKey.free(today, 3);
        assertThat(schedule.promptsFor(r, a.getId())).isEqualTo(schedule.promptsFor(r, a.getId()));
        assertThat(schedule.promptsFor(r, a.getId())).hasSize(7);
    }

    @Test
    void registrationValidatesInput() {
        assertThatThrownBy(() -> players.register("x", "x", "password123")).isInstanceOf(GameException.class);
        assertThatThrownBy(() -> players.register("validname", "v", "short")).isInstanceOf(GameException.class);
        assertThatThrownBy(() -> players.register("validname", "v", "lettersonly")).isInstanceOf(GameException.class);
        Player p = players.register("validname", "", "password123");
        assertThat(p.getPasswordHash()).startsWith("$2").doesNotContain("password123");
        assertThatThrownBy(() -> players.register("ValidName", "v", "password123")).isInstanceOf(GameException.class);
    }
}
