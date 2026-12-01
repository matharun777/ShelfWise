package com.shelfwise.exception;

public class NotFoundException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public NotFoundException(String what, Object id) {
        super(what + " not found: " + id);
    }
}
