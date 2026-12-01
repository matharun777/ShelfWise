package com.shelfwise.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Loan implements Identifiable<Integer> {

    private final int id;
    private final String itemId;
    private final String memberId;
    private final LocalDate issued;
    private final LocalDate due;
    private LocalDate returned;          // null while the item is still out
    private double finePaid;

    public Loan(int id, String itemId, String memberId, LocalDate issued, LocalDate due) {
        if (due.isBefore(issued)) throw new IllegalArgumentException("Due date before issue date");
        this.id = id;
        this.itemId = itemId;
        this.memberId = memberId;
        this.issued = issued;
        this.due = due;
    }

    public boolean isOpen() { return returned == null; }

    public long daysOverdue(LocalDate today) {
        LocalDate end = returned != null ? returned : today;
        return Math.max(0, ChronoUnit.DAYS.between(due, end));
    }

    public void close(LocalDate when, double fine) {
        if (!isOpen()) throw new IllegalStateException("Loan " + id + " is already closed");
        this.returned = when;
        this.finePaid = fine;
    }

    @Override public Integer getId() { return id; }
    public String getItemId() { return itemId; }
    public String getMemberId() { return memberId; }
    public LocalDate getIssued() { return issued; }
    public LocalDate getDue() { return due; }
    public LocalDate getReturned() { return returned; }
    public double getFinePaid() { return finePaid; }

    @Override public String toString() {
        return String.format("#%-4d %-8s %-18s issued %s  due %s  %s", id, itemId, memberId, issued, due,
                returned == null ? "OUT" : "returned " + returned + (finePaid > 0 ? String.format(" (fine Rs.%.0f)", finePaid) : ""));
    }
}
