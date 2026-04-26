package com.library.pattern;

import com.library.model.Book;
import com.library.repository.BookRepository;
import java.util.List;

/**
 * Strategy interface for book search (Strategy design pattern).
 *
 * Allows swapping search algorithms at runtime without changing the calling code.
 * Satisfies the Open/Closed Principle: add new strategies without modifying existing ones.
 */
public interface BookSearchStrategy {
    /**
     * @param query      the search term
     * @param repository the book data source
     * @return matching books
     */
    List<Book> search(String query, BookRepository repository);
}
