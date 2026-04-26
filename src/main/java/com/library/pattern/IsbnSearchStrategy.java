package com.library.pattern;

import com.library.model.Book;
import com.library.repository.BookRepository;
import java.util.List;
import java.util.Optional;

/** Search by exact or partial ISBN match. */
public class IsbnSearchStrategy implements BookSearchStrategy {
    @Override
    public List<Book> search(String query, BookRepository repository) {
        Optional<Book> hit = repository.findByIsbn(query.trim());
        return hit.map(List::of).orElse(List.of());
    }
}
