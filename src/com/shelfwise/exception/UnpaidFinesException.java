package com.shelfwise.exception;

public class UnpaidFinesException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public UnpaidFinesException(String memberName, long overdueItems) {
        super(memberName + " has " + overdueItems + " overdue item(s). Return them before borrowing more.");
    }
}
