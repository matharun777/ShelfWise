package com.shelfwise.model;

public class DVD extends LibraryItem implements Reservable {

    private final int minutes;

    public DVD(String id, String title, int minutes, int year, int copies) {
        super(id, title, year, copies);
        if (minutes <= 0) throw new IllegalArgumentException("Duration must be positive");
        this.minutes = minutes;
    }

    @Override public int getLoanDays() { return 7; }
    @Override public String getType() { return "DVD"; }
    @Override public String getDetails() { return minutes + " min"; }

    /** DVDs are popular - keep them for only 1 day for the reserver. */
    @Override public int holdDays() { return 1; }

    public int getMinutes() { return minutes; }
}
