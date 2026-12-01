package com.shelfwise.exception;

public class ItemUnavailableException extends LibraryException {
    private static final long serialVersionUID = 1L;

    private final boolean canReserve;

    public ItemUnavailableException(String message, boolean canReserve) {
        super(message);
        this.canReserve = canReserve;
    }

    /** lets the UI offer "Do you want to reserve it?" */
    public boolean canReserve() {
        return canReserve;
    }
}
