package com.longshot.catalog;

/** Content categories, matching the {@code category} column of the seed CSV files. */
public enum Category {
    PROFESSOR("Faculty"),
    LAB_CENTER("Labs & Centers"),
    CAMPUS_LOCATION("Campus"),
    FACILITY("Sports Facilities"),
    SPORTS("Sports"),
    CLUB("Clubs"),
    KUNSHAN_DISCOVERY("Kunshan & Beyond"),
    EVENT_TRADITION("Events & Traditions"),
    ACADEMIC_PROGRAM("Programs"),
    HISTORY_MILESTONE("History"),
    STUDENT_PROJECT("Student Projects");

    private final String displayName;

    Category(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }
}
