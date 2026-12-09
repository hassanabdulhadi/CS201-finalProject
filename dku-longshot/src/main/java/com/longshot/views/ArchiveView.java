package com.longshot.views;

import com.longshot.game.DiveService;
import com.longshot.game.DiveService.DiveState;
import com.longshot.game.GameClock;
import com.longshot.game.RunKey;
import com.longshot.security.CurrentPlayer;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

/** Every past day since launch, newest first, with the player's daily and practice scores. */
@Route(value = "archive", layout = MainLayout.class)
@PageTitle("Archive | Long Shot: DKU Edition")
@PermitAll
public class ArchiveView extends Div {

    public ArchiveView(DiveService dive, CurrentPlayer current, GameClock clock) {
        addClassName("page");
        add(Ui.pageHead("History", "Archive",
                "Replay any past day as practice. Practice runs show the real answer lists but never count for the leaderboard."));

        long playerId = current.require().getId();
        Div timeline = new Div();
        timeline.addClassName("timeline");
        LocalDate today = clock.today();
        int i = 0;
        for (LocalDate d = today.minusDays(1); !d.isBefore(dive.launchDate()); d = d.minusDays(1)) {
            DiveState practice = dive.state(playerId, RunKey.practice(d));
            String state = practice.finished() ? "done" : practice.started() ? "progress" : "open";
            RouterLink item = new RouterLink();
            item.setRoute(ArchivePlayView.class, new RouteParameters("day", d.toString()));
            item.addClassNames("tl-item", "tl-" + state);
            item.getStyle().set("--i", String.valueOf(Math.min(i++, 14)));

            Span node = new Span();
            node.addClassName("tl-node");
            Span dow = new Span(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            dow.addClassName("tl-dow");
            Span date = new Span(d.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + d.getDayOfMonth());
            date.addClassName("tl-date");
            Div when = new Div(dow, date);
            when.addClassName("tl-when");

            Span first = new Span(practice.prompts().get(0).prompt().text());
            first.addClassName("tl-first");
            Span more = new Span("+ " + (practice.prompts().size() - 1) + " more prompts");
            more.addClassName("tl-more");
            Div body = new Div(first, more);
            body.addClassName("tl-body");

            Div status = new Div();
            status.addClassName("tl-status");
            if (practice.finished()) {
                Span pts = new Span();
                pts.addClassNames("count", "tl-score");
                pts.getStyle().set("--score", String.valueOf(practice.totalPoints()));
                Span max = new Span("/ " + practice.maxPoints());
                max.addClassName("tl-max");
                Div bar = new Div();
                bar.addClassName("mini-bar");
                Div fill = new Div();
                fill.addClassName("mini-bar-fill");
                fill.getStyle().set("--p", String.format(Locale.ROOT, "%.3f", practice.totalPoints() / (double) practice.maxPoints()));
                bar.add(fill);
                status.add(new Div(pts, max), bar);
            } else {
                Span label = new Span(practice.started() ? "In progress · resume" : "Not played · play");
                label.addClassName("tl-label");
                status.add(label);
            }
            item.add(node, when, body, status);
            timeline.add(item);
        }
        if (timeline.getComponentCount() == 0) {
            Paragraph empty = new Paragraph("No past days yet - the archive fills up from " + dive.launchDate() + ".");
            empty.addClassName("muted");
            timeline.add(empty);
        }
        add(timeline);
    }
}
