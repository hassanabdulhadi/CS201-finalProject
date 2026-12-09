package com.longshot.views;

import com.longshot.catalog.Category;
import com.longshot.security.CurrentPlayer;
import com.longshot.service.CollectionService;
import com.longshot.service.CollectionService.Found;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Every distinct DKU answer the player has found, with progress per category. */
@Route(value = "collection", layout = MainLayout.class)
@PageTitle("My Long Shots | Long Shot: DKU Edition")
@PermitAll
public class CollectionView extends Div {

    public CollectionView(CollectionService service, CurrentPlayer current) {
        addClassName("page");
        CollectionService.Collection c = service.collection(current.require().getId());
        add(Ui.pageHead("Your collection", "My Long Shots", "Every DKU answer you have found, across all runs."));

        Div stats = new Div(stat(c.distinct(), "answers found", 0), stat(c.total(), "possible answers", 1),
                stat(c.longShots(), "Long Shots (100 pts)", 2));
        stats.addClassName("stats");
        add(stats);

        Div progress = new Div();
        progress.addClassName("progress-list");
        int i = 0;
        for (Map.Entry<Category, int[]> e : c.progress().entrySet()) {
            int[] p = e.getValue();
            Div row = new Div();
            row.addClassName("progress-row");
            row.getStyle().set("--i", String.valueOf(i++));
            Span label = new Span(e.getKey().getDisplayName());
            label.addClassName("progress-label");
            Span count = new Span(p[0] + " / " + p[1]);
            count.addClassNames("muted", "progress-count");
            Div fill = new Div();
            fill.addClassName("bar-fill");
            fill.getStyle().set("--p", String.format(java.util.Locale.ROOT, "%.4f", p[0] / (double) Math.max(1, p[1])));
            Div bar = new Div(fill);
            bar.addClassName("bar");
            bar.getElement().setAttribute("role", "progressbar");
            bar.getElement().setAttribute("aria-valuemin", "0");
            bar.getElement().setAttribute("aria-valuemax", String.valueOf(p[1]));
            bar.getElement().setAttribute("aria-valuenow", String.valueOf(p[0]));
            bar.getElement().setAttribute("aria-label", e.getKey().getDisplayName());
            row.add(label, bar, count);
            progress.add(row);
        }
        add(sectionTitle("Progress by category"), progress);

        if (!c.recent().isEmpty()) {
            Div recent = new Div();
            recent.addClassName("recent");
            int j = 0;
            for (Found f : c.recent()) {
                Span n = new Span(f.entry().name());
                n.addClassName("recent-name");
                Span cat = new Span(f.entry().category().getDisplayName());
                cat.addClassName("recent-cat");
                Div r = new Div(n, cat, Ui.tierBadge(f.bestTier(), false));
                r.addClassName("recent-item");
                r.getStyle().set("--i", String.valueOf(j++));
                recent.add(r);
            }
            add(sectionTitle("Recent finds"), recent);
        }

        List<Found> all = new ArrayList<>(c.found().values());
        all.sort(Comparator.comparingInt(Found::bestPoints).reversed().thenComparing(f -> f.entry().name()));
        Grid<Found> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_NO_BORDER, GridVariant.LUMO_ROW_STRIPES);
        grid.addColumn(f -> f.entry().name()).setHeader("Answer").setFlexGrow(3).setSortable(true);
        grid.addColumn(f -> f.entry().category().getDisplayName()).setHeader("Category").setFlexGrow(1).setSortable(true);
        grid.addComponentColumn(f -> Ui.tierBadge(f.bestTier(), true)).setHeader("Best").setFlexGrow(1)
                .setComparator(Comparator.comparingInt(Found::bestPoints));
        grid.addColumn(Found::times).setHeader("Used").setFlexGrow(0).setWidth("80px").setSortable(true);
        grid.addComponentColumn(f -> {
            if (f.entry().sourceUrl() == null) return new Span();
            Anchor a = new Anchor(f.entry().sourceUrl(), "source");
            a.setTarget("_blank");
            a.getElement().setAttribute("rel", "noopener noreferrer");
            return a;
        }).setHeader("Source").setFlexGrow(0).setWidth("100px");
        grid.setItems(all);
        grid.setAllRowsVisible(all.size() <= 30);
        grid.addClassName("found-grid");
        add(sectionTitle("All found answers"));
        if (all.isEmpty()) {
            Paragraph empty = new Paragraph("Nothing yet - play today's run to start your collection.");
            empty.addClassName("muted");
            add(empty);
        } else {
            add(grid);
        }
    }

    private static H2 sectionTitle(String text) {
        H2 h = new H2(text);
        h.addClassName("section-title");
        return h;
    }

    private Div stat(int value, String label, int index) {
        Span v = new Span();
        v.addClassNames("count", "stat-value");
        v.getStyle().set("--score", String.valueOf(value));
        v.getElement().setAttribute("aria-label", String.valueOf(value));
        Span l = new Span(label);
        l.addClassName("stat-label");
        Div d = new Div(v, l);
        d.addClassName("stat");
        d.getStyle().set("--i", String.valueOf(index));
        return d;
    }
}
