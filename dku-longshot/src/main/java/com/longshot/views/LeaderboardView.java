package com.longshot.views;

import com.longshot.security.CurrentPlayer;
import com.longshot.service.LeaderboardService;
import com.longshot.service.LeaderboardService.Board;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.EnumMap;

@Route(value = "leaderboard", layout = MainLayout.class)
@PageTitle("Leaderboard | Long Shot: DKU Edition")
@PermitAll
public class LeaderboardView extends Div {

    private final LeaderboardService service;
    private final long me;
    private final Div table = new Div();

    public LeaderboardView(LeaderboardService service, CurrentPlayer current) {
        this.service = service;
        this.me = current.require().getId();
        addClassName("page");
        add(Ui.pageHead("Rankings", "Leaderboard",
                "Today, All-time and Best single day count daily runs. Free play has its own board. Archive practice never counts."));
        EnumMap<Board, Tab> tabs = new EnumMap<>(Board.class);
        Tabs bar = new Tabs();
        bar.addClassName("board-tabs");
        for (Board b : Board.values()) {
            Tab t = new Tab(b.label());
            tabs.put(b, t);
            bar.add(t);
        }
        bar.addSelectedChangeListener(e -> tabs.forEach((b, t) -> { if (t == e.getSelectedTab()) show(b); }));
        table.addClassName("board");
        add(bar, table);
        show(Board.TODAY);
    }

    private void show(Board b) {
        table.removeAll();
        LeaderboardService.Result r = service.board(b, me, 10);
        if (r.top().isEmpty()) {
            Paragraph empty = new Paragraph("No scores on this board yet. Finish a run to be the first.");
            empty.addClassNames("muted", "board-empty");
            table.add(empty);
            return;
        }
        int rank = 1;
        boolean meShown = false;
        for (LeaderboardService.Row row : r.top()) {
            table.add(row(rank++, row, b));
            meShown |= row.playerId() == me;
        }
        if (!meShown && r.me() != null) {
            Span gap = new Span("…");
            gap.addClassName("board-gap");
            table.add(gap, row(r.myRank(), r.me(), b));
        }
        Paragraph count = new Paragraph(r.players() + (r.players() == 1 ? " player" : " players") + " on this board");
        count.addClassNames("muted", "board-count");
        table.add(count);
    }

    private Div row(int rank, LeaderboardService.Row row, Board b) {
        Span rk = new Span(String.valueOf(rank));
        rk.addClassName("board-rank");
        Span avatar = new Span(row.name().isEmpty() ? "?" : row.name().substring(0, 1).toUpperCase());
        avatar.addClassName("board-avatar");
        Span name = new Span(row.name());
        name.addClassName("board-name");
        Div who = new Div(avatar, name);
        who.addClassName("board-who");
        if (row.playerId() == me) {
            Span you = new Span("you");
            you.addClassName("board-you");
            who.add(you);
        }
        Span value = new Span();
        value.addClassNames("count", "board-value");
        value.getStyle().set("--score", String.valueOf(row.score()));
        Span unit = new Span(b == Board.LONG_SHOTS ? "found" : "pts");
        unit.addClassName("board-unit");
        Div score = new Div(value, unit);
        score.addClassName("board-score");
        score.getElement().setAttribute("aria-label", row.score() + (b == Board.LONG_SHOTS ? " Long Shots" : " points"));
        Div d = new Div(rk, who, score);
        d.addClassName("board-row");
        d.getStyle().set("--i", String.valueOf(Math.min(rank, 12)));
        if (row.playerId() == me) d.addClassName("board-me");
        if (rank <= 3) d.addClassName("board-top" + rank);
        return d;
    }
}
