package com.shelfwise.model;

import java.util.regex.Pattern;

/** Abstract member: students and faculty have different limits and fines. */
public abstract class Member implements Identifiable<String> {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final String id;
    private String name;
    private String email;

    protected Member(String id, String name, String email) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Member id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required");
        if (email == null || !EMAIL.matcher(email).matches()) throw new IllegalArgumentException("Invalid email: " + email);
        this.id = id.trim().toUpperCase();
        this.name = name.trim();
        this.email = email.trim();
    }

    public abstract int maxLoans();

    /** Fine in rupees for each day late. */
    public abstract double finePerDay();

    public abstract String getType();

    @Override public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public void setName(String name) { this.name = name; }

    @Override public boolean equals(Object o) { return o instanceof Member m && id.equals(m.id); }
    @Override public int hashCode() { return id.hashCode(); }
    @Override public String toString() { return String.format("%-18s %-24s %-8s %s", id, name, getType(), email); }
}
