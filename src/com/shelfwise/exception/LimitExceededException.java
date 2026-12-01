package com.shelfwise.exception;

public class LimitExceededException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public LimitExceededException(String memberName, int limit) {
        super(memberName + " already has " + limit + " item(s) - the maximum allowed");
    }
}
