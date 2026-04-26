package com.library.pattern;

import com.library.model.Book;
import com.library.repository.BookRepository;
import java.util.List;

/** Search by author name fragment (case-insensitive). */
public class AuthorSearchStrategy implements BookSearchStrategy {
    @Override
    public List<Book> search(String query, BookRepository repository) {
        return repository.findByAuthor(query);
    }
}
