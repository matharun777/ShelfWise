package com.shelfwise.model;

public class Magazine extends LibraryItem {

    private final int issueNumber;

    public Magazine(String id, String title, int issueNumber, int year, int copies) {
        super(id, title, year, copies);
        this.issueNumber = issueNumber;
    }

    @Override public int getLoanDays() { return 3; }
    @Override public String getType() { return "Magazine"; }
    @Override public String getDetails() { return "Issue " + issueNumber; }

    public int getIssueNumber() { return issueNumber; }
}
