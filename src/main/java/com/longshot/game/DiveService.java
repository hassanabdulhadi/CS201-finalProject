package com.longshot.game;

import com.longshot.catalog.AnswerIndex;
import com.longshot.catalog.Catalog;
import com.longshot.catalog.Entry;
import com.longshot.catalog.Prompt;
import com.longshot.config.GameProperties;
import com.longshot.model.DiveEntry;
import com.longshot.repository.DiveEntryRepository;
import com.longshot.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * The game engine. All rules are enforced here on the server; the browser only displays state.
 * <ul>
 *   <li>Same 7 prompts for everyone on a date ({@link DailySchedule}).</li>
 *   <li>Prompts are played in order; a prompt's timer starts on the server when it is first shown.</li>
 *   <li>A guess counts only if it arrives within 25 s (+ a small network grace). After that the prompt scores 0.</li>
 *   <li>Wrong guesses are allowed until time runs out. The first valid answer locks the prompt.</li>
 *   <li>An answer already used for another prompt of the same run is refused (checked with a {@link HashSet}).</li>
 *   <li>Today's shared run counts for the daily leaderboards. Past days can be replayed as practice (never counts).</li>
 *   <li>Free play: unlimited runs, each with its own random prompts ({@link RunKey.Mode#FREE}).</li>
 * </ul>
 */
@Service
public class DiveService {

    public enum Status { LOCKED, READY, ACTIVE, DONE }

    public enum Outcome { ACCEPTED, NOT_FOUND, ALREADY_USED, TIME_UP, EMPTY }

    public record PromptState(int index, Prompt prompt, Status status, long remainingMillis, DiveEntry entry) {
        public int points() { return entry != null && entry.isFinished() ? entry.getPoints() : 0; }
    }

    public record DiveState(RunKey run, List<PromptState> prompts) {
        public LocalDate day() { return run.day(); }
        public boolean practice() { return !run.isDaily(); }
        public int totalPoints() { return prompts.stream().mapToInt(PromptState::points).sum(); }
        public int maxPoints() { return prompts.size() * Tier.LONG_SHOT.points(); }
        public boolean finished() { return prompts.stream().allMatch(p -> p.status() == Status.DONE); }
        public boolean started() { return prompts.stream().anyMatch(p -> p.entry() != null); }
        /** Index of the first prompt that is not done, or -1 when the run is complete. */
        public int currentIndex() {
            for (PromptState p : prompts) if (p.status() != Status.DONE) return p.index();
            return -1;
        }
    }

    public record GuessResult(Outcome outcome, String message, PromptState state, RarityScorer.Scored scored, boolean fuzzy) { }

    private final DailySchedule schedule;
    private final Catalog catalog;
    private final RarityScorer scorer;
    private final DiveEntryRepository dives;
    private final PlayerRepository players;
    private final GameClock clock;
    private final GameProperties props;

    public DiveService(DailySchedule schedule, Catalog catalog, RarityScorer scorer, DiveEntryRepository dives,
                       PlayerRepository players, GameClock clock, GameProperties props) {
        this.schedule = schedule;
        this.catalog = catalog;
        this.scorer = scorer;
        this.dives = dives;
        this.players = players;
        this.clock = clock;
        this.props = props;
    }

    // ------------------------------------------------------------------ state

    @Transactional
    public DiveState state(long playerId, RunKey run) {
        validate(run, false);
        List<Prompt> prompts = schedule.promptsFor(run, playerId);
        Map<Integer, DiveEntry> byIndex = new HashMap<>();
        for (DiveEntry e : dives.findRun(playerId, run)) {
            finalizeIfExpired(e);
            byIndex.put(e.getPromptIndex(), e);
        }
        List<PromptState> out = new ArrayList<>(prompts.size());
        boolean previousDone = true;
        for (int i = 0; i < prompts.size(); i++) {
            DiveEntry e = byIndex.get(i);
            Status st;
            if (e != null && e.isFinished()) st = Status.DONE;
            else if (e != null) st = Status.ACTIVE;
            else st = previousDone ? Status.READY : Status.LOCKED;
            out.add(new PromptState(i, prompts.get(i), st, remaining(e), e));
            previousDone = st == Status.DONE;
        }
        return new DiveState(run, List.copyOf(out));
    }

    /** Shows prompt {@code index} and starts its timer (or resumes it if already started). */
    @Transactional
    public PromptState start(long playerId, RunKey run, int index) {
        validate(run, true);
        DiveState s = state(playerId, run);
        if (index < 0 || index >= s.prompts().size()) throw new GameException("No such prompt.");
        PromptState ps = s.prompts().get(index);
        if (ps.status() == Status.LOCKED) throw new GameException("Finish the earlier prompts first.");
        if (ps.status() != Status.READY) return ps;
        DiveEntry e = new DiveEntry(players.getReferenceById(playerId), run, index, ps.prompt().id(), clock.now());
        dives.saveAndFlush(e); // unique (player, day, mode, runNo, index) blocks double starts
        return new PromptState(index, ps.prompt(), Status.ACTIVE, props.limitMillis(), e);
    }

    @Transactional
    public GuessResult guess(long playerId, RunKey run, int index, String typed) {
        validate(run, false);
        LocalDate day = run.day();
        DiveEntry e = dives.findSlot(playerId, run, index)
                .orElseThrow(() -> new GameException("This prompt has not started."));
        Prompt prompt = catalog.prompt(e.getPromptId()).orElseThrow();
        if (e.isFinished()) {
            return new GuessResult(e.isTimedOut() ? Outcome.TIME_UP : Outcome.ACCEPTED, "This prompt is already finished.",
                    stateOf(index, prompt, e), null, false);
        }
        if (finalizeIfExpired(e)) {
            return new GuessResult(Outcome.TIME_UP, "Time's up - no points for this one.", stateOf(index, prompt, e), null, false);
        }
        String text = typed == null ? "" : typed.trim();
        if (text.isEmpty()) {
            return new GuessResult(Outcome.EMPTY, "Type an answer first.", stateOf(index, prompt, e), null, false);
        }
        if (text.length() > 120) text = text.substring(0, 120);

        Optional<AnswerIndex.Match> match = prompt.match(text);
        if (match.isEmpty()) {
            e.addWrongGuess();
            return new GuessResult(Outcome.NOT_FOUND, "\"" + text + "\" is not on our verified list for this prompt. Keep trying!",
                    stateOf(index, prompt, e), null, false);
        }
        // An answer can fit several entries ("Volleyball" = men's or women's club). Skip any already used today,
        // then count it as the most common remaining one, so a vague answer never scores more than a precise one.
        Set<String> used = usedElsewhere(playerId, run, index);
        List<String> open = match.get().candidates().stream().filter(id -> !used.contains(id)).toList();
        if (open.isEmpty()) {
            Entry u = catalog.entry(match.get().entryId()).orElseThrow();
            return new GuessResult(Outcome.ALREADY_USED, "You already used " + u.name() + " in this run. Pick a different answer.",
                    stateOf(index, prompt, e), null, false);
        }
        LinkedHashMap<String, RarityScorer.Scored> pool = scorer.scorePool(prompt, catalog.prior(day), crowdCounts(prompt.id(), playerId));
        String answerId = open.stream().max(Comparator.comparingDouble(id -> pool.get(id).ratio())).orElseThrow();
        RarityScorer.Scored scored = pool.get(answerId);
        e.accept(answerId, scored.entry().name(), text, scored.tier(), scored.explanation(prompt.size()), clock.now());
        String msg = scored.entry().name() + " - " + scored.tier().label() + ", +" + scored.points() + " points"
                + (match.get().fuzzy() ? " (typo forgiven)" : "");
        return new GuessResult(Outcome.ACCEPTED, msg, stateOf(index, prompt, e), scored, match.get().fuzzy());
    }

    /** Called by the UI when its countdown reaches zero; the server decides whether time is really up. */
    @Transactional
    public PromptState expire(long playerId, RunKey run, int index) {
        DiveEntry e = dives.findSlot(playerId, run, index)
                .orElseThrow(() -> new GameException("This prompt has not started."));
        finalizeIfExpired(e);
        return stateOf(index, catalog.prompt(e.getPromptId()).orElseThrow(), e);
    }

    @Transactional
    public void resetPractice(long playerId, LocalDate day) {
        validate(RunKey.practice(day), false);
        dives.deletePractice(playerId, day);
    }

    /**
     * The free-play run to show: the latest one if it is unfinished, otherwise a new one (next run number).
     * A new run gets no database rows until its first prompt starts.
     */
    @Transactional
    public RunKey currentFreeRun(long playerId) {
        Optional<DiveEntry> last = dives.findFirstByPlayerIdAndModeOrderByRunNoDescPromptIndexAsc(playerId, RunKey.Mode.FREE);
        if (last.isEmpty()) return RunKey.free(clock.today(), 1);
        RunKey key = last.get().runKey();
        return state(playerId, key).finished() ? nextFreeRun(playerId) : key;
    }

    @Transactional(readOnly = true)
    public RunKey nextFreeRun(long playerId) {
        int last = dives.findFirstByPlayerIdAndModeOrderByRunNoDescPromptIndexAsc(playerId, RunKey.Mode.FREE)
                .map(DiveEntry::getRunNo).orElse(0);
        return RunKey.free(clock.today(), last + 1);
    }

    // ------------------------------------------------------------------ results

    /** Current scoring of a prompt's full answer list (for the reveal after the run). */
    @Transactional(readOnly = true)
    public LinkedHashMap<String, RarityScorer.Scored> reveal(Prompt prompt, LocalDate day) {
        return scorer.scorePool(prompt, catalog.prior(day), crowdCounts(prompt.id(), -1L));
    }

    public String shareText(DiveState s) {
        String what = switch (s.run().mode()) {
            case DAILY -> s.day().toString();
            case PRACTICE -> s.day() + " (practice)";
            case FREE -> "free play #" + s.run().runNo();
        };
        StringBuilder sb = new StringBuilder("Long Shot: DKU Edition ").append(what).append('\n');
        for (PromptState p : s.prompts()) {
            Tier t = p.entry() != null && p.entry().getTier() != null ? p.entry().getTier() : Tier.MISS;
            sb.append(t.square());
        }
        sb.append("  ").append(s.totalPoints()).append('/').append(s.maxPoints());
        return sb.toString();
    }

    public LocalDate launchDate() { return props.launchDate(); }

    public long limitMillis() { return props.limitMillis(); }

    // ------------------------------------------------------------------ helpers

    /**
     * @param starting true when a new prompt is being started (free runs can only be started today, since their
     *                 day is the day they were created)
     */
    private void validate(RunKey run, boolean starting) {
        LocalDate today = clock.today();
        LocalDate day = run.day();
        if (day.isAfter(today)) throw new GameException("That day hasn't happened yet.");
        switch (run.mode()) {
            case DAILY -> { if (!day.equals(today)) throw new GameException("Only today's run counts. Past days can be replayed as practice."); }
            case PRACTICE -> {
                if (day.isBefore(props.launchDate())) throw new GameException("The archive starts on " + props.launchDate() + ".");
                if (day.equals(today)) throw new GameException("Play today's prompts on the Daily page.");
            }
            case FREE -> {
                if (run.runNo() < 1) throw new GameException("No such free-play run.");
                if (starting && !day.equals(today)) throw new GameException("That free-play run has ended. Start a new one.");
            }
        }
    }

    private Instant deadline(DiveEntry e) { return e.getStartedAt().plusMillis(props.limitMillis()); }

    private long remaining(DiveEntry e) {
        if (e == null) return props.limitMillis();
        if (e.isFinished()) return 0;
        return Math.max(0, Duration.between(clock.now(), deadline(e)).toMillis());
    }

    /** @return true if the entry was (or now is) finished because time ran out */
    private boolean finalizeIfExpired(DiveEntry e) {
        if (e.isFinished()) return e.isTimedOut();
        if (clock.now().isAfter(deadline(e).plusMillis(props.graceMillis()))) {
            e.timeOut(deadline(e));
            return true;
        }
        return false;
    }

    private PromptState stateOf(int index, Prompt prompt, DiveEntry e) {
        return new PromptState(index, prompt, e.isFinished() ? Status.DONE : Status.ACTIVE, remaining(e), e);
    }

    private Set<String> usedElsewhere(long playerId, RunKey run, int index) {
        HashSet<String> used = new HashSet<>();
        for (DiveEntry d : dives.findRun(playerId, run)) {
            if (d.getPromptIndex() != index && d.getAnswerId() != null) used.add(d.getAnswerId());
        }
        return used;
    }

    private Map<String, Long> crowdCounts(String promptId, long excludePlayer) {
        HashMap<String, Long> m = new HashMap<>();
        for (Object[] row : dives.answerCounts(promptId, excludePlayer)) {
            m.put((String) row[0], ((Number) row[1]).longValue());
        }
        return m;
    }
}
