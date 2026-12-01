package com.shelfwise.model;

import java.util.Objects;

/**
 * Base class for everything on the shelf.
 * Abstract: you can't have a "generic item", only a Book, Magazine or DVD.
 * Encapsulation: copy counts can only change through borrowCopy()/returnCopy().
 */
public abstract class LibraryItem implements Identifiable<String>, Comparable<LibraryItem> {

    private final String id;
    private String title;
    private int year;
    private int totalCopies;
    private int availableCopies;

    protected LibraryItem(String id, String title, int year, int totalCopies) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Item id is required");
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Title is required");
        if (totalCopies < 1) throw new IllegalArgumentException("Copies must be at least 1");
        this.id = id.trim().toUpperCase();
        this.title = title.trim();
        this.year = year;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }

    /** Each type decides how long it can be borrowed (polymorphism). */
    public abstract int getLoanDays();

    /** "Book", "Magazine", "DVD" - used in reports and in the CSV file. */
    public abstract String getType();

    /** Extra info that differs per type, eg. author for books. */
    public abstract String getDetails();

    // template method: same layout for every type, the parts come from the subclasses
    public final String describe() {
        return String.format("%-8s %-9s %-34s %-28s %4d  %d/%d", id, getType(), shorten(title, 34),
                shorten(getDetails(), 28), year, availableCopies, totalCopies);
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    /** The only way the available count goes down - it can never go below 0. */
    public void checkOut() {
        if (availableCopies == 0) throw new IllegalStateException("No copies of " + id + " left");
        availableCopies--;
    }

    /** The only way it goes up - it can never go above the total. */
    public void checkIn() {
        if (availableCopies == totalCopies) throw new IllegalStateException("All copies of " + id + " are already in");
        availableCopies++;
    }

    /** Used when loading from a file. */
    public void restoreAvailable(int available) {
        if (available < 0 || available > totalCopies) throw new IllegalArgumentException("Bad available count");
        availableCopies = available;
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    @Override public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = Objects.requireNonNull(title); }
    public int getYear() { return year; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    public void addCopies(int n) {
        if (n < 1) throw new IllegalArgumentException("Add at least one copy");
        totalCopies += n;
        availableCopies += n;
    }

    /** Natural order = by title (used by TreeSet / sorted listing). */
    @Override
    public int compareTo(LibraryItem other) {
        int c = title.compareToIgnoreCase(other.title);
        return c != 0 ? c : id.compareTo(other.id);
    }

    @Override public boolean equals(Object o) {
        return o instanceof LibraryItem other && id.equals(other.id);
    }

    @Override public int hashCode() { return id.hashCode(); }

    @Override public String toString() { return getType() + " " + id + " \"" + title + "\""; }
}
