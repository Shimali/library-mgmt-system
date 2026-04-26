package com.library.pattern;

import com.library.model.Book;
import com.library.model.Patron;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Factory class for creating domain objects (Factory design pattern).
 *
 * Centralises object creation logic and ID generation so that callers
 * don't need to understand how IDs are constructed.
 *
 * Satisfies Single Responsibility: one class owns object-creation logic.
 */
public class LibraryEntityFactory {

    private static final AtomicLong patronCounter = new AtomicLong(1000);
    private static final AtomicLong loanCounter   = new AtomicLong(1);

    // Prevent instantiation — all methods are static
    private LibraryEntityFactory() {}

    /** Create a Book (ISBN supplied by caller — it's a real-world identifier). */
    public static Book createBook(String isbn, String title, String author,
                                  int publicationYear, String genre) {
        return new Book(isbn, title, author, publicationYear, genre);
    }

    /** Create a Patron with an auto-generated ID. */
    public static Patron createPatron(String name, String email, String phone) {
        String id = "P" + patronCounter.getAndIncrement();
        return new Patron(id, name, email, phone);
    }

    /** Create a Patron with a caller-supplied ID (e.g. from an external system). */
    public static Patron createPatron(String patronId, String name, String email, String phone) {
        return new Patron(patronId, name, email, phone);
    }

    /** Generate a unique loan ID. */
    public static String generateLoanId() {
        return "L" + loanCounter.getAndIncrement() + "-" + UUID.randomUUID().toString().substring(0, 6);
    }
}
