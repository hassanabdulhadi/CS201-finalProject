package com.longshot.views;

import com.longshot.security.CurrentPlayer;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.RouterLink;

/** App shell: header, side navigation, mobile bottom navigation and the "unofficial" disclaimer. */
public class MainLayout extends AppLayout {

    public MainLayout(CurrentPlayer currentPlayer) {
        setPrimarySection(Section.DRAWER);
        addClassName("ls-shell");

        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Menu");
        Div spacer = new Div();
        spacer.addClassName("spacer");
        String name = currentPlayer.get().map(p -> p.getDisplayName()).orElse("");
        Span avatar = new Span(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        avatar.addClassName("avatar");
        Span who = new Span(name);
        who.addClassName("who");
        Div player = new Div(avatar, who);
        player.addClassName("player-chip");
        Button logout = new Button(VaadinIcon.SIGN_OUT.create(), e -> currentPlayer.logout());
        logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        logout.addClassName("logout");
        logout.getElement().setAttribute("aria-label", "Log out");
        logout.getElement().setAttribute("title", "Log out");
        Header header = new Header(toggle, brand("header-brand"), spacer, player, logout);
        header.addClassName("ls-header");
        addToNavbar(header);

        SideNav nav = new SideNav();
        nav.addClassName("main-nav");
        nav.addItem(new SideNavItem("Today's run", DailyView.class, VaadinIcon.TIMER.create()));
        nav.addItem(new SideNavItem("Free play", FreePlayView.class, VaadinIcon.REFRESH.create()));
        nav.addItem(new SideNavItem("Archive", ArchiveView.class, VaadinIcon.CALENDAR.create()));
        nav.addItem(new SideNavItem("My Long Shots", CollectionView.class, VaadinIcon.STAR.create()));
        nav.addItem(new SideNavItem("Leaderboard", LeaderboardView.class, VaadinIcon.TROPHY.create()));
        nav.addItem(new SideNavItem("How it works", RulesView.class, VaadinIcon.QUESTION_CIRCLE.create()));
        Span navLabel = new Span("Play");
        navLabel.addClassName("nav-label");
        Footer f = new Footer();
        f.addClassName("drawer-footer");
        Span unofficial = new Span("Unofficial");
        unofficial.addClassName("unofficial-chip");
        Span note = new Span("Student project. Not affiliated with or endorsed by Duke Kunshan University. "
                + "Answers come from public DKU pages and OpenStreetMap.");
        f.add(unofficial, note);
        Div drawer = new Div(brand("drawer-brand"), navLabel, nav, f);
        drawer.addClassName("drawer");
        addToDrawer(drawer);

        Div bottom = new Div(link("Today", VaadinIcon.TIMER, DailyView.class), link("Free play", VaadinIcon.REFRESH, FreePlayView.class),
                link("Mine", VaadinIcon.STAR, CollectionView.class), link("Ranks", VaadinIcon.TROPHY, LeaderboardView.class),
                link("Archive", VaadinIcon.CALENDAR, ArchiveView.class));
        bottom.addClassName("bottom-nav");
        getElement().appendChild(Ui.ambient().getElement(), bottom.getElement());
    }

    /** Logo mark + "LONG SHOT" wordmark + "DKU Edition". */
    private static Div brand(String extraClass) {
        Span word = new Span("LONG SHOT");
        word.addClassName("brand");
        Span edition = new Span("DKU Edition");
        edition.addClassName("edition");
        Div text = new Div(word, edition);
        text.addClassName("brand-text");
        Div b = new Div(Ui.logoMark(), text);
        b.addClassNames("brand-block", extraClass);
        return b;
    }

    private RouterLink link(String text, VaadinIcon icon, Class<? extends Component> view) {
        RouterLink l = new RouterLink();
        l.setRoute(view);
        l.add(icon.create(), new Span(text));
        l.addClassName("bottom-link");
        return l;
    }
}
