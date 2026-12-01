package com.shelfwise.model;

public class StudentMember extends Member {

    private final int year;

    public StudentMember(String id, String name, String email, int year) {
        super(id, name, email);
        if (year < 1 || year > 4) throw new IllegalArgumentException("Year must be 1-4");
        this.year = year;
    }

    @Override public int maxLoans() { return 3; }
    @Override public double finePerDay() { return 2.0; }
    @Override public String getType() { return "Student"; }

    public int getYear() { return year; }
}
