package com.longshot.views;

import com.longshot.game.DiveService;
import com.longshot.game.RunKey;
import com.longshot.security.CurrentPlayer;
import com.longshot.views.components.DivePlayer;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

/**
 * Unlimited runs. Each run draws a fresh random set of 7 prompts; "New run" starts the next one straight away.
 * The same rules apply (25 s timer on the server, rarity scoring); the best run goes on its own leaderboard.
 */
@Route(value = "play", layout = MainLayout.class)
@PageTitle("Free play | Long Shot: DKU Edition")
@PermitAll
public class FreePlayView extends Div {

    private final DiveService dive;
    private final long playerId;
    private final Div holder = new Div();
    private final Button again = new Button("New run with new questions", VaadinIcon.REFRESH.create());

    public FreePlayView(DiveService dive, CurrentPlayer current) {
        this.dive = dive;
        this.playerId = current.require().getId();
        addClassName("page");
        Div head = Ui.pageHead("Unlimited runs", "Free play", "No waiting: every run picks 7 new random prompts. "
                + "Your best run goes on the free-play leaderboard.");
        again.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        again.addClassNames("cta", "after-cta");
        again.addClickListener(e -> show(dive.nextFreeRun(playerId)));
        add(head, holder, again);
        show(dive.currentFreeRun(playerId));
    }

    private void show(RunKey run) {
        again.setVisible(false);
        holder.removeAll();
        holder.add(new DivePlayer(dive, playerId, run, () -> again.setVisible(true)));
    }
}
