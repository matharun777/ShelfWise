package com.shelfwise.model;

public class FacultyMember extends Member {

    private final String department;

    public FacultyMember(String id, String name, String email, String department) {
        super(id, name, email);
        this.department = department == null ? "" : department.trim();
    }

    @Override public int maxLoans() { return 10; }
    @Override public double finePerDay() { return 1.0; }
    @Override public String getType() { return "Faculty"; }

    public String getDepartment() { return department; }
}
