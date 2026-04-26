package com.library.repository;

import com.library.model.Book;
import java.util.*;
import java.util.stream.Collectors;

/**
 * In-memory implementation of BookRepository backed by a HashMap for O(1) ISBN lookups.
 */
public class InMemoryBookRepository implements BookRepository {

    // isbn -> Book
    private final Map<String, Book> store = new LinkedHashMap<>();

    @Override
    public void save(Book book) {
        store.put(book.getIsbn(), book);
    }

    @Override
    public void delete(String isbn) {
        store.remove(isbn);
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        return Optional.ofNullable(store.get(isbn));
    }

    @Override
    public List<Book> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Book> findByTitle(String titleFragment) {
        String lc = titleFragment.toLowerCase();
        return store.values().stream()
                .filter(b -> b.getTitle().toLowerCase().contains(lc))
                .collect(Collectors.toList());
    }

    @Override
    public List<Book> findByAuthor(String authorFragment) {
        String lc = authorFragment.toLowerCase();
        return store.values().stream()
                .filter(b -> b.getAuthor().toLowerCase().contains(lc))
                .collect(Collectors.toList());
    }

    @Override
    public List<Book> findByGenre(String genre) {
        String lc = genre.toLowerCase();
        return store.values().stream()
                .filter(b -> b.getGenre().toLowerCase().equals(lc))
                .collect(Collectors.toList());
    }

    @Override
    public List<Book> findAvailable() {
        return store.values().stream()
                .filter(Book::isAvailable)
                .collect(Collectors.toList());
    }
}
