package com.library.repository;

import java.util.*;

/**
 * Tracks reservation queues: for each ISBN, an ordered queue of patron IDs.
 * First-come, first-served.
 */
public class ReservationRepository {

    // isbn -> ordered queue of patronIds
    private final Map<String, Deque<String>> queues = new LinkedHashMap<>();

    /** Add patron to the tail of the reservation queue for this ISBN. */
    public void addReservation(String isbn, String patronId) {
        queues.computeIfAbsent(isbn, k -> new ArrayDeque<>()).addLast(patronId);
    }

    /** Remove and return the next patron in line (or empty if no one). */
    public Optional<String> pollNextPatron(String isbn) {
        Deque<String> q = queues.get(isbn);
        if (q == null || q.isEmpty()) return Optional.empty();
        String next = q.pollFirst();
        if (q.isEmpty()) queues.remove(isbn);
        return Optional.of(next);
    }

    /** Peek at who's next without removing. */
    public Optional<String> peekNextPatron(String isbn) {
        Deque<String> q = queues.get(isbn);
        if (q == null || q.isEmpty()) return Optional.empty();
        return Optional.of(q.peekFirst());
    }

    /** Cancel a specific patron's reservation. */
    public boolean cancelReservation(String isbn, String patronId) {
        Deque<String> q = queues.get(isbn);
        if (q == null) return false;
        boolean removed = q.remove(patronId);
        if (q.isEmpty()) queues.remove(isbn);
        return removed;
    }

    /** How many patrons are waiting for this book. */
    public int queueSize(String isbn) {
        Deque<String> q = queues.get(isbn);
        return q == null ? 0 : q.size();
    }

    public boolean hasQueue(String isbn) {
        return queues.containsKey(isbn) && !queues.get(isbn).isEmpty();
    }
}
