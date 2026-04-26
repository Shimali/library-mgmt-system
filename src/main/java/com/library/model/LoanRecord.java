package com.library.model;

import java.time.LocalDate;

/**
 * Immutable value object representing a single book loan event.
 * Records what was borrowed, by whom, when, and when returned.
 */
public class LoanRecord {

    private final String    loanId;
    private final String    patronId;
    private final String    isbn;
    private final String    bookTitle;
    private final String    bookGenre;
    private final LocalDate checkoutDate;
    private       LocalDate returnDate;     // null until returned
    private       String    branchId;       // branch from which book was borrowed

    public LoanRecord(String loanId, String patronId, Book book, String branchId) {
        this.loanId       = loanId;
        this.patronId     = patronId;
        this.isbn         = book.getIsbn();
        this.bookTitle    = book.getTitle();
        this.bookGenre    = book.getGenre();
        this.checkoutDate = LocalDate.now();
        this.branchId     = branchId;
    }

    // --- Getters ---
    public String    getLoanId()       { return loanId; }
    public String    getPatronId()     { return patronId; }
    public String    getIsbn()         { return isbn; }
    public String    getBookTitle()    { return bookTitle; }
    public String    getBookGenre()    { return bookGenre; }
    public LocalDate getCheckoutDate() { return checkoutDate; }
    public LocalDate getReturnDate()   { return returnDate; }
    public String    getBranchId()     { return branchId; }

    public boolean isReturned()        { return returnDate != null; }

    public void markReturned()         { this.returnDate = LocalDate.now(); }

    @Override
    public String toString() {
        return String.format("LoanRecord{id='%s', isbn='%s', patron='%s', checkout=%s, returned=%s}",
                loanId, isbn, patronId, checkoutDate, returnDate != null ? returnDate : "NOT YET");
    }
}
