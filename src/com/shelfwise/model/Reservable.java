package com.shelfwise.model;

/**
 * Items that students can put on hold when all copies are out.
 * Books and DVDs implement it, Magazines don't (they're reference only).
 * Shows an interface with a default method.
 */
public interface Reservable {
    /** How many days a returned copy is kept aside for the person who reserved it. */
    default int holdDays() {
        return 3;
    }
}
