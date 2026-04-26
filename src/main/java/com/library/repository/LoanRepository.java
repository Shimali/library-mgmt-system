package com.library.repository;

import com.library.model.LoanRecord;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages loan records (active + historical).
 */
public class LoanRepository {

    // loanId -> LoanRecord
    private final Map<String, LoanRecord> store = new LinkedHashMap<>();

    public void save(LoanRecord record)      { store.put(record.getLoanId(), record); }

    public Optional<LoanRecord> findById(String loanId) {
        return Optional.ofNullable(store.get(loanId));
    }

    /** All active (not yet returned) loans for a patron. */
    public List<LoanRecord> findActiveByPatron(String patronId) {
        return store.values().stream()
                .filter(r -> r.getPatronId().equals(patronId) && !r.isReturned())
                .collect(Collectors.toList());
    }

    /** Active loan for a specific ISBN (there should be at most one). */
    public Optional<LoanRecord> findActiveByIsbn(String isbn) {
        return store.values().stream()
                .filter(r -> r.getIsbn().equals(isbn) && !r.isReturned())
                .findFirst();
    }

    public List<LoanRecord> findAll()        { return new ArrayList<>(store.values()); }
}
