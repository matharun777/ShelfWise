package com.shelfwise.exception;

/**
 * Base checked exception for every business-rule failure.
 * Checked (extends Exception) so the compiler forces the UI to handle it.
 */
public class LibraryException extends Exception {
    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }
}
