package com.library.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents a book in the library system.
 * Encapsulates all book-related data with controlled access via getters/setters.
 */
public class Book {

    private final String isbn;        // Immutable unique identifier
    private String title;
    private String author;
    private int publicationYear;
    private String genre;
    private BookStatus status;
    private String branchId;          // Which branch holds this copy

    public enum BookStatus {
        AVAILABLE,
        BORROWED,
        RESERVED,
        TRANSFERRED
    }

    // Constructor enforces required fields
    public Book(String isbn, String title, String author, int publicationYear, String genre) {
        if (isbn == null || isbn.isBlank()) throw new IllegalArgumentException("ISBN cannot be blank");
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Title cannot be blank");
        if (author == null || author.isBlank()) throw new IllegalArgumentException("Author cannot be blank");
        if (publicationYear < 0 || publicationYear > LocalDate.now().getYear())
            throw new IllegalArgumentException("Invalid publication year: " + publicationYear);

        this.isbn = isbn.trim();
        this.title = title.trim();
        this.author = author.trim();
        this.publicationYear = publicationYear;
        this.genre = genre != null ? genre.trim() : "Unknown";
        this.status = BookStatus.AVAILABLE;
    }

    // --- Getters ---
    public String getIsbn()            { return isbn; }
    public String getTitle()           { return title; }
    public String getAuthor()          { return author; }
    public int getPublicationYear()    { return publicationYear; }
    public String getGenre()           { return genre; }
    public BookStatus getStatus()      { return status; }
    public String getBranchId()        { return branchId; }

    // --- Setters (isbn intentionally omitted — immutable) ---
    public void setTitle(String title) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Title cannot be blank");
        this.title = title.trim();
    }
    public void setAuthor(String author) {
        if (author == null || author.isBlank()) throw new IllegalArgumentException("Author cannot be blank");
        this.author = author.trim();
    }
    public void setPublicationYear(int year) { this.publicationYear = year; }
    public void setGenre(String genre)       { this.genre = genre != null ? genre.trim() : "Unknown"; }
    public void setStatus(BookStatus status) { this.status = Objects.requireNonNull(status); }
    public void setBranchId(String branchId) { this.branchId = branchId; }

    public boolean isAvailable() { return status == BookStatus.AVAILABLE; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Book)) return false;
        return isbn.equals(((Book) o).isbn);
    }

    @Override
    public int hashCode() { return isbn.hashCode(); }

    @Override
    public String toString() {
        return String.format("Book{isbn='%s', title='%s', author='%s', year=%d, status=%s}",
                isbn, title, author, publicationYear, status);
    }
}
