package com.longshot.catalog;

import java.time.LocalDate;

/**
 * One researched DKU item (a possible answer). Loaded from the seed CSVs, never edited at runtime.
 *
 * @param group           the {@code scarcity_group} column (e.g. "assistant", "water-town")
 * @param discoveryMethod QUIZ, LOCATION or EVENT_CODE (used only by the familiarity prior)
 * @param status          VERIFIED, NEEDS_REVIEW, ARCHIVED ...
 * @param searchText      lower-case name, subtitle, clue and description, used to count cross-mentions
 */
public record Entry(String id, Category category, String name, String subtitle, String group,
                    Double latitude, Double longitude, LocalDate keyDate, boolean dateVerified,
                    String distinctiveReason, String discoveryMethod,
                    String sourceUrl, String sourceName, String status, String searchText) {

    public boolean hasCoordinates() { return latitude != null && longitude != null; }

    public boolean needsReview() { return !"VERIFIED".equalsIgnoreCase(status); }

    public boolean archived() { return "ARCHIVED".equalsIgnoreCase(status); }
}
