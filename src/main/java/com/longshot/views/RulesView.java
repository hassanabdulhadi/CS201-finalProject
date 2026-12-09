package com.longshot.views;

import com.longshot.catalog.Catalog;
import com.longshot.catalog.Prompt;
import com.longshot.game.Tier;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@Route(value = "how-to-play", layout = MainLayout.class)
@PageTitle("How it works | Long Shot: DKU Edition")
@PermitAll
public class RulesView extends Div {

    public RulesView(Catalog catalog) {
        addClassName("page");
        add(Ui.pageHead("Rules", "How it works", "Seven prompts, 25 seconds each. The rarer your valid answer, the more it scores."));
        add(section("The run",
                "Every day (Asia/Shanghai time) everyone gets the same 7 prompts, like \"Name a DKU research lab\".",
                "You have 25 seconds per prompt. The timer runs on the server, so reloading the page does not pause it.",
                "Wrong guesses cost nothing. Keep typing until you hit a valid answer or the time runs out (0 points).",
                "You can't use the same answer twice in one run.",
                "Spelling: capitals, spaces, punctuation and accents are ignored, common short forms are accepted (\"Zhouzhuang\", \"MixC\", \"HEMA\"), and a small typo is forgiven."));

        Div tiers = new Div();
        tiers.addClassName("tier-table");
        for (Tier t : Tier.values()) {
            if (t == Tier.MISS) continue;
            tiers.add(Ui.tierBadge(t, true));
        }
        H2 scoring = new H2("Scoring");
        scoring.addClassName("section-title");
        add(scoring, tiers);
        add(section(null,
                "Rarer valid answers score more. An answer's rarity is its estimated share of all answers to that prompt, compared with an even split.",
                "Before anyone has played, the estimate comes from a deterministic catalog rarity score: small groups, far-away places, event-only items, recent verified dates and documented one-of-a-kind features count as rarer.",
                "As players answer, real popularity takes over (with smoothing, so a few players can't flip a tier at once). Your points are fixed at the moment you answer.",
                "After each prompt you see why your answer scored what it did. After the run you can open every accepted answer, grouped by tier."));

        add(section("Where the answers come from",
                "All " + catalog.entries().size() + " answers were researched from public Duke Kunshan University web pages and OpenStreetMap on 2026-12-08. Each answer links its source.",
                "Nothing is invented. Items whose details could not be fully confirmed are marked \"needs review\" in the answer lists.",
                "No student names are used. This is an unofficial student project, not affiliated with or endorsed by DKU."));

        Div prompts = new Div();
        prompts.addClassName("prompt-list");
        for (Prompt p : catalog.prompts()) {
            prompts.add(new Div(new Span(p.text()), Ui.chip(p.size() + " answers", "chip-size")));
        }
        H2 all = new H2("All " + catalog.prompts().size() + " prompts");
        all.addClassName("section-title");
        add(all, prompts);
    }

    private Div section(String title, String... paragraphs) {
        Div d = new Div();
        d.addClassName("rules-section");
        if (title != null) {
            H2 h = new H2(title);
            h.addClassName("section-title");
            d.add(h);
        }
        UnorderedList ul = new UnorderedList();
        for (String p : paragraphs) ul.add(new ListItem(p));
        d.add(ul);
        return d;
    }
}
