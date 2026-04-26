package com.library.exception;

/** Thrown when an operation is attempted on a book that does not exist. */
public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException(String isbn) {
        super("Book not found with ISBN: " + isbn);
    }
}
