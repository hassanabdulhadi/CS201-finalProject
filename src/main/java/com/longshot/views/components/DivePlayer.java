package com.longshot.views.components;

import com.longshot.catalog.Prompt;
import com.longshot.game.DiveService;
import com.longshot.game.DiveService.DiveState;
import com.longshot.game.DiveService.GuessResult;
import com.longshot.game.DiveService.PromptState;
import com.longshot.game.DiveService.Status;
import com.longshot.game.GameException;
import com.longshot.game.RarityScorer;
import com.longshot.game.RunKey;
import com.longshot.game.Tier;
import com.longshot.model.DiveEntry;
import com.longshot.structures.GuessHistory;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;

import java.time.LocalDate;
import java.util.*;

/**
 * Plays one run (today's, a practice run of an archive day, or a free-play run). All rules live in
 * {@link DiveService}; this component only renders the state it gets back.
 * <ul>
 *   <li>{@code queue} - {@link ArrayDeque} used as a FIFO <b>queue</b> of the prompts still to play
 *       ({@code offer}/{@code poll}/{@code peek} O(1)).</li>
 *   <li>{@code history} - {@link GuessHistory}, an {@link ArrayDeque} <b>stack</b> of this prompt's guesses, newest on top.</li>
 *   <li>{@code nodes} - an {@link ArrayList} of the 7 progress nodes. They are created once and only their CSS
 *       classes change, so the browser can animate between states (done / current / upcoming).</li>
 *   <li>The countdown uses Vaadin server polling (4 times a second); the server re-checks the time on every guess.</li>
 * </ul>
 * Animation is pure CSS: Java only sets classes and CSS variables such as {@code --score} and {@code --p}.
 */
public class DivePlayer extends Div {

    private static final int POLL_MS = 250;
    private static final long EXPIRE_AFTER_MS = 1_700; // just past the server's grace period

    private final DiveService dive;
    private final long playerId;
    private final RunKey run;
    private final LocalDate day;
    private final Runnable onFinished;

    private final ArrayDeque<Integer> queue = new ArrayDeque<>();
    private final GuessHistory history = new GuessHistory(6);

    // persistent HUD (progress track + score), updated in place so CSS transitions run
    private final Div track = new Div();
    private final Div trackFill = new Div();
    private final ArrayList<Span> nodes = new ArrayList<>();
    private final Span scoreNum = new Span();
    private final Span scoreMax = new Span();
    private final Div meterFill = new Div();
    private final Div body = new Div();

    private Registration pollReg;
    private int activeIndex = -1;
    private long deadlineMillis;
    private ProgressBar timerBar;
    private Span timerText;
    private TextField input;
    private Paragraph feedback;
    private Div historyList;
    private Button submit;

    public DivePlayer(DiveService dive, long playerId, RunKey run, Runnable onFinished) {
        this.dive = dive;
        this.playerId = playerId;
        this.run = run;
        this.day = run.day();
        this.onFinished = onFinished;
        addClassName("dive-player");

        track.addClassName("track");
        Div rail = new Div();
        rail.addClassName("track-rail");
        trackFill.addClassName("track-fill");
        track.add(rail, trackFill);

        scoreNum.addClassName("score-num");
        scoreMax.addClassName("score-max");
        Span scoreLabel = new Span("points");
        scoreLabel.addClassName("score-label");
        Div scoreLine = new Div(scoreNum, scoreMax);
        scoreLine.addClassName("score-line");
        Div meter = new Div(meterFill);
        meter.addClassName("score-meter");
        meterFill.addClassName("score-meter-fill");
        Div score = new Div(scoreLabel, scoreLine, meter);
        score.addClassName("hud-score");

        Div hud = new Div(track, score);
        hud.addClassName("hud");
        body.addClassName("dive-body");
        add(hud, body);
        render();
    }

    // ------------------------------------------------------------------ rendering

    private void render() {
        track.removeClassName("replay");
        DiveState s = dive.state(playerId, run);
        renderTop(s);
        queue.clear();
        for (PromptState p : s.prompts()) if (p.status() != Status.DONE) queue.offer(p.index());
        if (queue.isEmpty()) {
            showResults(s);
            return;
        }
        PromptState next = s.prompts().get(queue.peek());
        if (next.status() == Status.ACTIVE) {
            showActive(next);
        } else if (!s.started()) {
            showIntro(s);
        } else {
            showContinue(next);
        }
    }

    /** Updates the progress track and score in place (no re-creation, so colour/width/number changes animate). */
    private void renderTop(DiveState s) {
        List<PromptState> ps = s.prompts();
        if (nodes.isEmpty()) {
            for (int i = 0; i < ps.size(); i++) {
                Span n = new Span(String.valueOf(i + 1));
                n.addClassName("node");
                n.getStyle().set("--i", String.valueOf(i));
                nodes.add(n);
                track.add(n);
            }
        }
        int done = 0;
        int current = s.currentIndex();
        for (PromptState p : ps) {
            Span n = nodes.get(p.index());
            n.getClassNames().removeIf(c -> c.startsWith("is-") || c.startsWith("tier-"));
            if (p.status() == Status.DONE) {
                done++;
                Tier t = p.entry() != null && p.entry().getTier() != null ? p.entry().getTier() : Tier.MISS;
                n.addClassNames("is-done", "tier-" + t.css());
                n.getElement().setAttribute("title", "Prompt " + (p.index() + 1) + ": " + t.label() + " · " + p.points());
            } else if (p.index() == current) {
                n.addClassName("is-current");
                n.getElement().setAttribute("title", "Prompt " + (p.index() + 1) + ": now");
            } else {
                n.addClassName("is-upcoming");
                n.getElement().setAttribute("title", "Prompt " + (p.index() + 1));
            }
        }
        double progress = ps.size() <= 1 ? 1 : Math.min(done, ps.size() - 1) / (double) (ps.size() - 1);
        trackFill.getStyle().set("--p", String.format(Locale.ROOT, "%.4f", progress));
        int total = s.totalPoints();
        scoreNum.getStyle().set("--score", String.valueOf(total));
        scoreNum.getElement().setAttribute("aria-label", total + " points");
        scoreMax.setText("/ " + s.maxPoints());
        meterFill.getStyle().set("--p", String.format(Locale.ROOT, "%.4f", total / (double) s.maxPoints()));
    }

    private void showIntro(DiveState s) {
        stopPolling();
        body.removeAll();
        Div hero = new Div();
        hero.addClassNames("stage", "intro");
        Span eyebrow = new Span(run.label());
        eyebrow.addClassName("eyebrow");
        H2 h = new H2("How rare can you go?");
        h.addClassName("intro-title");

        Div facts = new Div(fact(String.valueOf(s.prompts().size()), "prompts about DKU and Kunshan"),
                fact(dive.limitMillis() / 1000 + "s", "on the clock for each one"),
                fact("10–100", "points: the rarer the answer, the more it scores"));
        facts.addClassName("facts");

        Paragraph p2 = new Paragraph("Wrong guesses cost nothing - keep typing until the clock runs out.");
        Paragraph p3 = new Paragraph(switch (run.mode()) {
            case DAILY -> "Everyone gets the same prompts today. Your score goes on the leaderboard.";
            case PRACTICE -> "Practice runs never count for the leaderboard.";
            case FREE -> "Fresh random prompts. Play as many runs as you like - your best run goes on the free-play board.";
        });
        p2.addClassName("muted");
        p3.addClassName("muted");
        Button start = new Button("Start", VaadinIcon.PLAY.create(), e -> startNext());
        start.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        start.addClassName("cta");
        hero.add(eyebrow, h, facts, p2, p3, start);
        body.add(hero);
    }

    private Div fact(String big, String small) {
        Span b = new Span(big);
        b.addClassName("fact-big");
        Span t = new Span(small);
        t.addClassName("fact-text");
        Div d = new Div(b, t);
        d.addClassName("fact");
        return d;
    }

    private void showContinue(PromptState next) {
        stopPolling();
        body.removeAll();
        Div hero = new Div();
        hero.addClassNames("stage", "intro");
        Span eyebrow = new Span("Up next");
        eyebrow.addClassName("eyebrow");
        H2 h = new H2("Prompt " + (next.index() + 1) + " of " + nodes.size());
        h.addClassName("intro-title");
        Paragraph p = new Paragraph("The timer starts as soon as you continue.");
        p.addClassName("muted");
        Button go = new Button("Continue", VaadinIcon.PLAY.create(), e -> startNext());
        go.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        go.addClassName("cta");
        hero.add(eyebrow, h, p, go);
        body.add(hero);
    }

    private void startNext() {
        Integer idx = queue.peek();
        if (idx == null) {
            render();
            return;
        }
        try {
            PromptState ps = dive.start(playerId, run, idx);
            renderTop(dive.state(playerId, run));
            showActive(ps);
        } catch (GameException ex) {
            Ui.error(ex.getMessage());
            render();
        }
    }

    private void showActive(PromptState ps) {
        body.removeAll();
        history.clear();
        activeIndex = ps.index();
        deadlineMillis = System.currentTimeMillis() + ps.remainingMillis();

        Div stage = new Div();
        stage.addClassNames("stage", "question");

        Span num = new Span(String.format("%02d", ps.index() + 1));
        num.addClassName("q-number");
        Span of = new Span("/ " + String.format("%02d", nodes.size()));
        of.addClassName("q-of");
        Span topic = Ui.chip(topicLabel(ps.prompt().topic()), "chip-topic");
        Span size = Ui.chip(ps.prompt().size() + " valid answers", "chip-size");
        Div meta = new Div(topic, size);
        meta.addClassName("q-meta");
        Div head = new Div(new Div(num, of), meta);
        head.addClassName("q-head");

        H2 text = new H2(ps.prompt().text());
        text.addClassName("prompt-text");

        timerBar = new ProgressBar(0, 1, 1);
        timerBar.addClassName("timer-bar");
        timerText = new Span();
        timerText.addClassName("timer-text");
        Div timer = new Div(timerBar, timerText);
        timer.addClassName("timer");

        input = new TextField();
        input.setPlaceholder("Type your answer and press Enter");
        input.setValueChangeMode(ValueChangeMode.EAGER);
        input.setMaxLength(120);
        input.setClearButtonVisible(true);
        input.addClassName("answer-input");
        input.getElement().setAttribute("autocomplete", "off");
        input.getElement().setAttribute("aria-label", "Your answer");
        submit = new Button("Submit", VaadinIcon.ARROW_RIGHT.create(), e -> submitGuess());
        submit.setIconAfterText(true);
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.addClickShortcut(Key.ENTER);
        submit.addClassName("submit-btn");
        Div row = new Div(input, submit);
        row.addClassName("answer-row");

        feedback = new Paragraph();
        feedback.addClassName("feedback");
        feedback.getElement().setAttribute("aria-live", "polite");
        historyList = new Div();
        historyList.addClassName("history");

        stage.add(head, text, timer, row, feedback, historyList);
        body.add(stage);
        updateTimer();
        input.focus();
        startPolling();
    }

    private void submitGuess() {
        if (activeIndex < 0 || input == null) return;
        String typed = input.getValue();
        GuessResult r;
        try {
            r = dive.guess(playerId, run, activeIndex, typed);
        } catch (GameException ex) {
            Ui.error(ex.getMessage());
            return;
        }
        switch (r.outcome()) {
            case ACCEPTED -> {
                stopPolling();
                showReveal(r.state(), r.scored(), r.fuzzy());
            }
            case TIME_UP -> {
                stopPolling();
                showReveal(r.state(), null, false);
            }
            case EMPTY -> feedback.setText(r.message());
            case NOT_FOUND, ALREADY_USED -> {
                history.push(typed.trim());
                feedback.setText(r.message());
                feedback.getElement().getClassList().set("shake", false);
                feedback.getElement().getClassList().set("shake", true);
                input.clear();
                input.focus();
                renderHistory();
            }
        }
    }

    private void renderHistory() {
        historyList.removeAll();
        for (String g : history.newestFirst()) {
            Span s = new Span(g);
            s.addClassName("guess-miss");
            historyList.add(s);
        }
    }

    private void updateTimer() {
        if (timerBar == null) return;
        long left = deadlineMillis - System.currentTimeMillis();
        double frac = Math.max(0, Math.min(1, left / (double) dive.limitMillis()));
        timerBar.setValue(frac);
        long secs = Math.max(0, (left + 999) / 1000);
        timerText.setText(left > 0 ? secs + "s" : "Time!");
        timerBar.getElement().getClassList().set("timer-low", left <= 5_000);
        timerText.getElement().getClassList().set("timer-low", left <= 5_000);
        if (left <= 0 && input != null) {
            input.setEnabled(false);
            submit.setEnabled(false);
        }
        if (left <= -EXPIRE_AFTER_MS) {
            PromptState ps = dive.expire(playerId, run, activeIndex);
            if (ps.status() == Status.DONE) {
                stopPolling();
                showReveal(ps, null, false);
            }
        }
    }

    private void showReveal(PromptState ps, RarityScorer.Scored scored, boolean fuzzy) {
        activeIndex = -1;
        timerBar = null;
        DiveState s = dive.state(playerId, run);
        renderTop(s);
        queue.clear();
        for (PromptState p : s.prompts()) if (p.status() != Status.DONE) queue.offer(p.index());

        body.removeAll();
        Div stage = new Div();
        stage.addClassNames("stage", "reveal");
        DiveEntry e = ps.entry();
        Tier tier = e.getTier() == null ? Tier.MISS : e.getTier();
        stage.addClassName("reveal-" + tier.css());

        Span eyebrow = new Span("Prompt " + (ps.index() + 1) + " · " + ps.prompt().text());
        eyebrow.addClassName("eyebrow");
        H2 name = new H2(e.isTimedOut() ? "Time's up" : e.getAnswerName());
        name.addClassName("reveal-answer");

        Span pts = new Span();
        pts.addClassNames("count", "reveal-points", "tier-text-" + tier.css());
        pts.getStyle().set("--score", String.valueOf(e.getPoints()));
        pts.getElement().setAttribute("aria-label", "+" + e.getPoints() + " points");
        Span plus = new Span("+");
        plus.addClassNames("reveal-plus", "tier-text-" + tier.css());
        Div points = new Div(plus, pts);
        points.addClassName("reveal-points-wrap");

        Div badges = new Div(Ui.tierBadge(tier, true));
        badges.addClassName("reveal-badges");
        if (fuzzy && !e.isTimedOut()) badges.add(Ui.chip("typo forgiven: \"" + e.getTypedText() + "\"", "chip-size"));

        stage.add(eyebrow, name, points, badges);
        if (e.getExplanation() != null) {
            Paragraph why = new Paragraph(e.getExplanation());
            why.addClassName("explanation");
            stage.add(why);
        }
        stage.add(examples(ps.prompt(), e.getAnswerId()));

        Button next;
        if (queue.isEmpty()) {
            next = new Button("See results", VaadinIcon.FLAG_CHECKERED.create(), ev -> render());
        } else {
            next = new Button("Next prompt (" + (queue.peek() + 1) + "/" + s.prompts().size() + ")", VaadinIcon.ARROW_RIGHT.create(), ev -> startNext());
            next.setIconAfterText(true);
        }
        next.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        next.addClassName("cta");
        stage.add(next);
        body.add(stage);
        next.focus();
    }

    /** A taste of the answer list: the most obvious answers and some Long Shots. */
    private Div examples(Prompt prompt, String chosenId) {
        LinkedHashMap<String, RarityScorer.Scored> all = dive.reveal(prompt, day);
        List<RarityScorer.Scored> sorted = new ArrayList<>(all.values());
        sorted.sort(Comparator.comparingDouble(RarityScorer.Scored::ratio).reversed());
        Div d = new Div();
        d.addClassName("examples");
        if (sorted.get(0).tier() == sorted.get(sorted.size() - 1).tier()) {
            Paragraph same = new Paragraph("Every answer to this prompt is worth the same so far (" + sorted.get(0).tier().label()
                    + "). Scores spread out as more players answer.");
            same.addClassName("muted");
            d.add(same);
            return d;
        }
        d.add(exampleLine("Most obvious", sorted.subList(0, Math.min(3, sorted.size())), chosenId));
        List<RarityScorer.Scored> rare = new ArrayList<>(sorted.subList(Math.max(0, sorted.size() - 3), sorted.size()));
        Collections.reverse(rare);
        d.add(exampleLine("Rarest", rare, chosenId));
        return d;
    }

    private Div exampleLine(String label, List<RarityScorer.Scored> items, String chosenId) {
        Div p = new Div();
        p.addClassName("example-line");
        Span l = new Span(label);
        l.addClassName("example-label");
        Div names = new Div();
        names.addClassName("example-names");
        for (RarityScorer.Scored s : items) {
            Span n = new Span(s.entry().name());
            n.addClassName("tier-text-" + s.tier().css());
            if (s.entry().id().equals(chosenId)) n.addClassName("chosen");
            names.add(n);
        }
        p.add(l, names);
        return p;
    }

    // ------------------------------------------------------------------ results

    private void showResults(DiveState s) {
        stopPolling();
        body.removeAll();
        track.addClassName("replay"); // nodes settle into their final colours one after another
        Div results = new Div();
        results.addClassName("results");

        int total = s.totalPoints();
        double pct = total / (double) s.maxPoints();

        // 1) score reveal: ring fills, number counts up from 0, label fades in
        Span eyebrow = new Span(switch (run.mode()) {
            case DAILY -> "Today's result";
            case PRACTICE -> "Practice result · " + day;
            case FREE -> "Free play · run #" + run.runNo();
        });
        eyebrow.addClassName("eyebrow");
        Span big = new Span();
        big.addClassNames("count", "result-score");
        big.getStyle().set("--score", String.valueOf(total));
        big.getElement().setAttribute("aria-label", total + " of " + s.maxPoints() + " points");
        Span max = new Span("/ " + s.maxPoints());
        max.addClassName("result-max");
        Span label = new Span(runLabel(pct));
        label.addClassName("result-label");
        Div ringInner = new Div(big, max);
        ringInner.addClassName("ring-inner");
        Div ring = new Div(ringInner);
        ring.addClassName("score-ring");
        ring.getStyle().set("--pct", String.format(Locale.ROOT, "%.2f", pct * 100));
        Div scoreBlock = new Div(eyebrow, ring, label);
        scoreBlock.addClassName("result-score-block");

        Div hero = new Div(scoreBlock, shareCard(s));
        hero.addClassName("result-hero");
        results.add(hero);

        // 2) rows, one after another
        Div list = new Div();
        list.addClassName("result-list");
        H2 lh = new H2("Your answers");
        lh.addClassName("section-title");
        list.add(lh);
        for (PromptState p : s.prompts()) {
            DiveEntry e = p.entry();
            Tier t = e == null || e.getTier() == null ? Tier.MISS : e.getTier();
            Div row = new Div();
            row.addClassName("result-row");
            row.getStyle().set("--i", String.valueOf(p.index()));
            Span num = new Span(String.format("%02d", p.index() + 1));
            num.addClassNames("result-num", "tier-text-" + t.css());
            Span q = new Span(p.prompt().text());
            q.addClassName("result-q");
            Span ans = new Span(e == null || e.isTimedOut() ? "No answer" : e.getAnswerName());
            ans.addClassName("result-answer");
            if (e == null || e.isTimedOut()) ans.addClassName("muted");
            Div txt = new Div(q, ans);
            txt.addClassName("result-text");
            Span badge = Ui.tierBadge(t, true);
            badge.addClassName("result-badge");
            Div line = new Div(num, txt, badge);
            line.addClassName("result-line");
            row.add(line, answerList(p.prompt(), e == null ? null : e.getAnswerId()));
            list.add(row);
        }
        results.add(list);
        body.add(results);
        if (onFinished != null) onFinished.run();
    }

    private static String runLabel(double pct) {
        if (pct >= 0.7) return "Legendary run";
        if (pct >= 0.5) return "Sharp run";
        if (pct >= 0.3) return "Solid run";
        if (pct > 0) return "Warm-up run";
        return "Tough one - try again";
    }

    /** The shareable result card, plus the original copyable text (same {@link DiveService#shareText}). */
    private Div shareCard(DiveState s) {
        String text = dive.shareText(s);
        Div card = new Div();
        card.addClassName("share-card");

        Span mark = new Span();
        mark.addClassName("logo-mark");
        Span brand = new Span("LONG SHOT");
        brand.addClassName("share-brand");
        Span ed = new Span("DKU Edition");
        ed.addClassName("share-edition");
        Div top = new Div(mark, new Div(brand, ed));
        top.addClassName("share-top");

        Span when = new Span(switch (run.mode()) {
            case DAILY -> "Daily · " + day;
            case PRACTICE -> "Practice · " + day;
            case FREE -> "Free play #" + run.runNo();
        });
        when.addClassName("share-when");

        Span score = new Span();
        score.addClassNames("count", "share-score");
        score.getStyle().set("--score", String.valueOf(s.totalPoints()));
        Span max = new Span("/" + s.maxPoints());
        max.addClassName("share-max");
        Div scoreLine = new Div(score, max);
        scoreLine.addClassName("share-score-line");

        Div squares = new Div();
        squares.addClassName("share-squares");
        for (PromptState p : s.prompts()) {
            Tier t = p.entry() != null && p.entry().getTier() != null ? p.entry().getTier() : Tier.MISS;
            Span sq = new Span();
            sq.addClassNames("sq", "tier-" + t.css());
            sq.getStyle().set("--i", String.valueOf(p.index()));
            sq.getElement().setAttribute("title", (p.index() + 1) + ": " + t.label());
            squares.add(sq);
        }
        Span foot = new Span("Rare answers score more");
        foot.addClassName("share-foot");
        card.add(top, when, scoreLine, squares, foot);

        Pre plain = new Pre(text);
        plain.addClassName("share-text");
        Button copy = new Button("Copy result", VaadinIcon.COPY_O.create(), e -> {
            getElement().executeJs("if (navigator.clipboard) navigator.clipboard.writeText($0)", text);
            Ui.success("Result copied - paste it anywhere.");
        });
        copy.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        copy.addClassName("copy-btn");
        Div wrap = new Div(card, copy, plain);
        wrap.addClassName("share-wrap");
        return wrap;
    }

    /**
     * Every accepted answer of a prompt, grouped by tier (EnumMap keeps tier order), in an accordion that opens
     * smoothly with a CSS grid-rows transition. The toggle is a real button for keyboard users.
     */
    private Div answerList(Prompt prompt, String chosenId) {
        Div inner = new Div();
        inner.addClassName("acc-inner");
        EnumMap<Tier, List<RarityScorer.Scored>> byTier = new RarityScorer().byTier(dive.reveal(prompt, day).values());
        List<Tier> order = new ArrayList<>(byTier.keySet());
        Collections.reverse(order); // Long Shots first
        for (Tier t : order) {
            Div group = new Div();
            group.addClassName("answer-group");
            Span badge = Ui.tierBadge(t, true);
            Span count = new Span(byTier.get(t).size() + "");
            count.addClassName("answer-count");
            Div gh = new Div(badge, count);
            gh.addClassName("answer-group-head");
            Div names = new Div();
            names.addClassName("answer-names");
            for (RarityScorer.Scored s : byTier.get(t)) {
                Anchor a = new Anchor(s.entry().sourceUrl() == null ? "#" : s.entry().sourceUrl(), s.entry().name());
                a.setTarget("_blank");
                a.getElement().setAttribute("rel", "noopener noreferrer");
                a.getElement().setAttribute("title", s.entry().subtitle() == null ? "" : s.entry().subtitle());
                if (s.entry().id().equals(chosenId)) a.addClassName("chosen");
                if (s.entry().needsReview()) a.addClassName("needs-review");
                names.add(a);
            }
            group.add(gh, names);
            inner.add(group);
        }
        Div panel = new Div(inner);
        panel.addClassName("acc-panel");

        Div acc = new Div();
        acc.addClassName("acc");
        Span chevron = new Span();
        chevron.addClassName("chevron");
        NativeButton toggle = new NativeButton();
        toggle.addClassName("acc-toggle");
        toggle.add(chevron, new Span("All " + prompt.size() + " accepted answers"));
        toggle.getElement().setAttribute("aria-expanded", "false");
        toggle.addClickListener(e -> {
            boolean open = !acc.hasClassName("open");
            acc.setClassName("open", open);
            toggle.getElement().setAttribute("aria-expanded", String.valueOf(open));
        });
        acc.add(toggle, panel);
        return acc;
    }

    private static String topicLabel(String topic) {
        return switch (topic) {
            case "faculty" -> "Faculty";
            case "labs" -> "Research";
            case "sports" -> "Sports";
            case "campus" -> "Campus";
            case "kunshan" -> "Kunshan & beyond";
            case "clubs" -> "Student life";
            case "events" -> "Calendar & traditions";
            case "programs" -> "Programs";
            default -> topic;
        };
    }

    // ------------------------------------------------------------------ polling

    private void startPolling() {
        stopPolling();
        getUI().ifPresent(ui -> {
            ui.setPollInterval(POLL_MS);
            pollReg = ui.addPollListener(e -> updateTimer());
        });
    }

    private void stopPolling() {
        if (pollReg != null) {
            pollReg.remove();
            pollReg = null;
        }
        getUI().ifPresent(ui -> ui.setPollInterval(-1));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (activeIndex >= 0) startPolling();
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        stopPolling();
        super.onDetach(detachEvent);
    }

    /** Used by the archive page to start over. */
    public void reload() { render(); }
}
