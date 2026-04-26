package com.library.repository;

import com.library.model.Book;
import java.util.List;
import java.util.Optional;

/**
 * Repository abstraction for Book storage operations.
 *
 * Applying the Dependency Inversion Principle: high-level services depend on
 * this interface, not on a concrete in-memory or database implementation.
 */
public interface BookRepository {

    void   save(Book book);
    void   delete(String isbn);
    Optional<Book> findByIsbn(String isbn);

    List<Book> findAll();
    List<Book> findByTitle(String titleFragment);
    List<Book> findByAuthor(String authorFragment);
    List<Book> findByGenre(String genre);
    List<Book> findAvailable();
}
