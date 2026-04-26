package com.library.service;

import com.library.exception.BookNotFoundException;
import com.library.model.Book;
import com.library.pattern.BookSearchStrategy;
import com.library.pattern.LibraryEntityFactory;
import com.library.repository.BookRepository;

import java.util.List;
import java.util.logging.Logger;

/**
 * BookService handles all book management use-cases:
 * add, remove, update, and search.
 *
 * Depends on abstractions (BookRepository, BookSearchStrategy), not implementations.
 * This satisfies the Dependency Inversion Principle.
 */
public class BookService {

    private static final Logger log = Logger.getLogger(BookService.class.getName());

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    // ---------------------------------------------------------------- CRUD ---

    public Book addBook(String isbn, String title, String author, int year, String genre) {
        Book book = LibraryEntityFactory.createBook(isbn, title, author, year, genre);
        bookRepository.save(book);
        log.info("Added book: " + book);
        return book;
    }

    public void removeBook(String isbn) {
        Book book = getBookOrThrow(isbn);
        bookRepository.delete(isbn);
        log.info("Removed book: " + book);
    }

    /**
     * Update mutable fields. Pass null to leave a field unchanged.
     */
    public Book updateBook(String isbn, String newTitle, String newAuthor,
                           Integer newYear, String newGenre) {
        Book book = getBookOrThrow(isbn);
        if (newTitle  != null) book.setTitle(newTitle);
        if (newAuthor != null) book.setAuthor(newAuthor);
        if (newYear   != null) book.setPublicationYear(newYear);
        if (newGenre  != null) book.setGenre(newGenre);
        bookRepository.save(book);
        log.info("Updated book: " + book);
        return book;
    }

    // -------------------------------------------------------------- Search ---

    /** Pluggable search — caller supplies the strategy (Strategy Pattern). */
    public List<Book> search(String query, BookSearchStrategy strategy) {
        List<Book> results = strategy.search(query, bookRepository);
        log.info(String.format("Search '%s' returned %d results", query, results.size()));
        return results;
    }

    public List<Book> findAll()              { return bookRepository.findAll(); }
    public List<Book> findAvailable()        { return bookRepository.findAvailable(); }

    public Book getBookOrThrow(String isbn) {
        return bookRepository.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException(isbn));
    }
}
