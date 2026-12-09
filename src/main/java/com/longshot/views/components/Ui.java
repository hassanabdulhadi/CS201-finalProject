package com.longshot.views.components;

import com.longshot.game.Tier;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/** Small UI helpers shared by the views. */
public final class Ui {

    private Ui() { }

    public static void error(String msg) {
        Notification n = Notification.show(msg, 4000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static void success(String msg) {
        Notification n = Notification.show(msg, 3000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    /** Coloured tier pill, e.g. "Long Shot · 100". */
    public static Span tierBadge(Tier tier, boolean withPoints) {
        Span s = new Span(withPoints ? tier.label() + " · " + tier.points() : tier.label());
        s.addClassNames("tier-badge", "tier-" + tier.css());
        return s;
    }

    public static Span chip(String text, String... classes) {
        Span s = new Span(text);
        s.addClassName("chip");
        if (classes.length > 0) s.addClassNames(classes);
        return s;
    }

    /** Page heading: small coloured eyebrow, large title and an optional muted line. */
    public static Div pageHead(String eyebrow, String title, String subtitle) {
        Div d = new Div();
        d.addClassName("page-head");
        Span e = new Span(eyebrow);
        e.addClassName("eyebrow");
        H1 h = new H1(title);
        d.add(e, h);
        if (subtitle != null) {
            Paragraph p = new Paragraph(subtitle);
            p.addClassName("page-sub");
            d.add(p);
        }
        return d;
    }

    /** The Long Shot mark: a target with an arc flying into it, drawn entirely in CSS. */
    public static Span logoMark() {
        Span s = new Span();
        s.addClassName("logo-mark");
        s.getElement().setAttribute("aria-hidden", "true");
        return s;
    }

    /** Fixed, decorative background layer: drifting light orbs and a few sparse particles (CSS only). */
    public static Div ambient() {
        Div d = new Div();
        d.addClassName("ambient");
        d.getElement().setAttribute("aria-hidden", "true");
        for (int i = 1; i <= 3; i++) {
            Span orb = new Span();
            orb.addClassNames("orb", "orb-" + i);
            d.add(orb);
        }
        for (int i = 0; i < 14; i++) {
            Span dot = new Span();
            dot.addClassName("particle");
            d.add(dot);
        }
        return d;
    }
}
