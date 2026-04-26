package com.library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a library patron (member).
 * Tracks personal info, active loans, borrowing history, and reservations.
 */
public class Patron {

    private final String patronId;     // Immutable unique identifier
    private String name;
    private String email;
    private String phone;
    private final List<LoanRecord> borrowingHistory;
    private final List<String>    activeReservations; // ISBNs of reserved books
    private final List<String>    preferredGenres;    // For recommendation engine

    public Patron(String patronId, String name, String email, String phone) {
        if (patronId == null || patronId.isBlank()) throw new IllegalArgumentException("Patron ID cannot be blank");
        if (name == null || name.isBlank())         throw new IllegalArgumentException("Name cannot be blank");
        if (email == null || !email.contains("@"))  throw new IllegalArgumentException("Invalid email: " + email);

        this.patronId            = patronId.trim();
        this.name                = name.trim();
        this.email               = email.trim();
        this.phone               = phone != null ? phone.trim() : "";
        this.borrowingHistory    = new ArrayList<>();
        this.activeReservations  = new ArrayList<>();
        this.preferredGenres     = new ArrayList<>();
    }

    // --- Getters ---
    public String getPatronId()  { return patronId; }
    public String getName()      { return name; }
    public String getEmail()     { return email; }
    public String getPhone()     { return phone; }

    public List<LoanRecord> getBorrowingHistory()   { return Collections.unmodifiableList(borrowingHistory); }
    public List<String>     getActiveReservations() { return Collections.unmodifiableList(activeReservations); }
    public List<String>     getPreferredGenres()    { return Collections.unmodifiableList(preferredGenres); }

    // --- Setters ---
    public void setName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name cannot be blank");
        this.name = name.trim();
    }
    public void setEmail(String email) {
        if (email == null || !email.contains("@")) throw new IllegalArgumentException("Invalid email");
        this.email = email.trim();
    }
    public void setPhone(String phone) { this.phone = phone != null ? phone.trim() : ""; }

    // --- History / Reservation management ---
    public void addLoanRecord(LoanRecord record)         { borrowingHistory.add(Objects.requireNonNull(record)); }
    public void addReservation(String isbn)              { if (!activeReservations.contains(isbn)) activeReservations.add(isbn); }
    public void removeReservation(String isbn)           { activeReservations.remove(isbn); }
    public void addPreferredGenre(String genre)          { if (!preferredGenres.contains(genre)) preferredGenres.add(genre); }

    public boolean hasReservation(String isbn)           { return activeReservations.contains(isbn); }

    /** Returns how many times this patron has borrowed a book of the given genre. */
    public long genreBorrowCount(String genre) {
        return borrowingHistory.stream()
                .filter(r -> genre.equalsIgnoreCase(r.getBookGenre()))
                .count();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patron)) return false;
        return patronId.equals(((Patron) o).patronId);
    }

    @Override
    public int hashCode() { return patronId.hashCode(); }

    @Override
    public String toString() {
        return String.format("Patron{id='%s', name='%s', email='%s'}", patronId, name, email);
    }
}
