package com.longshot.views;

import com.longshot.game.DiveService;
import com.longshot.game.GameClock;
import com.longshot.game.RunKey;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.longshot.security.CurrentPlayer;
import com.longshot.views.components.DivePlayer;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.Duration;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Today's run | Long Shot: DKU Edition")
@PermitAll
public class DailyView extends Div {

    public DailyView(DiveService dive, CurrentPlayer current, GameClock clock) {
        addClassName("page");
        Div head = Ui.pageHead("Daily challenge · " + clock.today(), "Today's run",
                "Same 7 prompts for everyone today (Asia/Shanghai time).");
        Paragraph next = new Paragraph();
        next.addClassNames("muted", "after-note");
        Button again = new Button("Play again with new questions", VaadinIcon.REFRESH.create(),
                e -> getUI().ifPresent(ui -> ui.navigate(FreePlayView.class)));
        again.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        again.addClassNames("cta", "after-cta");
        again.setVisible(false);
        DivePlayer player = new DivePlayer(dive, current.require().getId(), RunKey.daily(clock.today()), () -> {
            Duration d = clock.untilTomorrow();
            next.setText("New daily prompts in " + d.toHours() + " h " + d.toMinutesPart() + " min. "
                    + "No need to wait: free play gives you unlimited runs with fresh questions.");
            again.setVisible(true);
        });
        add(head, player, again, next);
    }
}
