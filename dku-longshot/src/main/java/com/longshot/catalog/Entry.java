package com.longshot.catalog;

/**
 * One researched DKU item (a possible answer). Loaded from the seed CSVs, never edited at runtime.
 *
 * @param group  the {@code scarcity_group} column (e.g. "assistant", "water-town"), used to build prompt pools
 * @param status VERIFIED, NEEDS_REVIEW, ARCHIVED ...
 */
public record Entry(String id, Category category, String name, String subtitle, String group,
                    String sourceUrl, String sourceName, String status) {

    public boolean needsReview() { return !"VERIFIED".equalsIgnoreCase(status); }

    public boolean archived() { return "ARCHIVED".equalsIgnoreCase(status); }
}
