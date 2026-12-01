package com.shelfwise.model;

public class Book extends LibraryItem implements Reservable {

    private final String author;
    private final String isbn;
    private final String subject;

    public Book(String id, String title, String author, String isbn, String subject, int year, int copies) {
        super(id, title, year, copies);
        this.author = author == null ? "" : author.trim();
        this.isbn = isbn == null ? "" : isbn.trim();
        this.subject = subject == null ? "" : subject.trim();
    }

    @Override public int getLoanDays() { return 14; }
    @Override public String getType() { return "Book"; }
    @Override public String getDetails() { return author; }

    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public String getSubject() { return subject; }
}
