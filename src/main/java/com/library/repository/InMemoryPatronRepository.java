package com.library.repository;

import com.library.model.Patron;
import java.util.*;
import java.util.stream.Collectors;

public class InMemoryPatronRepository implements PatronRepository {

    private final Map<String, Patron> store = new LinkedHashMap<>();

    @Override
    public void save(Patron patron)          { store.put(patron.getPatronId(), patron); }

    @Override
    public void delete(String patronId)      { store.remove(patronId); }

    @Override
    public Optional<Patron> findById(String patronId) {
        return Optional.ofNullable(store.get(patronId));
    }

    @Override
    public List<Patron> findAll()            { return new ArrayList<>(store.values()); }

    @Override
    public List<Patron> findByName(String nameFragment) {
        String lc = nameFragment.toLowerCase();
        return store.values().stream()
                .filter(p -> p.getName().toLowerCase().contains(lc))
                .collect(Collectors.toList());
    }
}
