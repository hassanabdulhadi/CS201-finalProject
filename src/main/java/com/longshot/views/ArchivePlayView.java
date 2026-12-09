package com.longshot.views;

import com.longshot.game.DiveService;
import com.longshot.game.GameException;
import com.longshot.game.RunKey;
import com.longshot.security.CurrentPlayer;
import com.longshot.views.components.DivePlayer;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Route(value = "archive/:day", layout = MainLayout.class)
@PageTitle("Practice | Long Shot: DKU Edition")
@PermitAll
public class ArchivePlayView extends Div implements BeforeEnterObserver {

    private final DiveService dive;
    private final CurrentPlayer current;

    public ArchivePlayView(DiveService dive, CurrentPlayer current) {
        this.dive = dive;
        this.current = current;
        addClassName("page");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();
        RouterLink back = new RouterLink("← Archive", ArchiveView.class);
        back.addClassName("back-link");
        add(back);
        LocalDate day;
        try {
            day = LocalDate.parse(event.getRouteParameters().get("day").orElse(""));
        } catch (DateTimeParseException e) {
            add(new Paragraph("Unknown date."));
            return;
        }
        long playerId = current.require().getId();
        try {
            dive.state(playerId, RunKey.practice(day)); // validates the date
        } catch (GameException e) {
            add(new Paragraph(e.getMessage()));
            return;
        }
        add(Ui.pageHead("Practice · never counts for the leaderboard",
                day.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + ", " + day, null));
        Div holder = new Div();
        Button reset = new Button("Replay this day", VaadinIcon.REFRESH.create());
        reset.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        reset.setVisible(false);
        DivePlayer player = new DivePlayer(dive, playerId, RunKey.practice(day), () -> reset.setVisible(true));
        reset.addClickListener(e -> {
            dive.resetPractice(playerId, day);
            Ui.success("Practice run reset.");
            reset.setVisible(false);
            player.reload();
        });
        holder.add(player);
        add(holder, reset);
    }
}
