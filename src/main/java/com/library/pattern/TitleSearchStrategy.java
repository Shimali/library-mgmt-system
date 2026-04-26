package com.library.pattern;

import com.library.model.Book;
import com.library.repository.BookRepository;
import java.util.List;

/** Search by title fragment (case-insensitive). */
public class TitleSearchStrategy implements BookSearchStrategy {
    @Override
    public List<Book> search(String query, BookRepository repository) {
        return repository.findByTitle(query);
    }
}
