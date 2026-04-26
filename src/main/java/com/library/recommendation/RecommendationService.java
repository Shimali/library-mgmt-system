package com.library.recommendation;

import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.repository.BookRepository;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * RecommendationService generates personalised book suggestions for a patron.
 *
 * Algorithm (Strategy composed internally):
 *  1. Tally genres from the patron's full borrowing history.
 *  2. Score every available book by how well its genre matches those frequencies.
 *  3. Exclude books already read or currently borrowed by the patron.
 *  4. Blend with the patron's explicit preferred-genre list (double weight).
 *  5. Return the top-N highest-scoring books.
 *
 * Data-structure choice:
 *  - LinkedHashMap for genre → score to maintain insertion order (tie-breaking).
 *  - PriorityQueue (max-heap) for O(n log k) top-N extraction.
 */
public class RecommendationService {

    private static final Logger log = Logger.getLogger(RecommendationService.class.getName());

    private final BookRepository bookRepository;

    public RecommendationService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Returns up to {@code limit} recommended books for the given patron.
     */
    public List<Book> recommend(Patron patron, int limit) {
        if (limit <= 0) return Collections.emptyList();

        // --- Step 1: build genre frequency map from borrowing history ---
        Map<String, Double> genreScore = new LinkedHashMap<>();

        for (LoanRecord record : patron.getBorrowingHistory()) {
            String genre = normalise(record.getBookGenre());
            genreScore.merge(genre, 1.0, Double::sum);
        }

        // --- Step 2: boost preferred genres (2× weight) ---
        for (String preferred : patron.getPreferredGenres()) {
            String genre = normalise(preferred);
            genreScore.merge(genre, 2.0, Double::sum);
        }

        if (genreScore.isEmpty()) {
            // Cold start: no history — return newest available books
            log.info("Cold-start recommendation for patron " + patron.getPatronId());
            return bookRepository.findAvailable().stream()
                    .sorted(Comparator.comparingInt(Book::getPublicationYear).reversed())
                    .limit(limit)
                    .collect(Collectors.toList());
        }

        // --- Step 3: collect ISBNs already seen by this patron ---
        Set<String> alreadyRead = patron.getBorrowingHistory().stream()
                .map(LoanRecord::getIsbn)
                .collect(Collectors.toSet());

        // --- Step 4: score available books ---
        // PriorityQueue as max-heap (reversed natural order on score)
        PriorityQueue<ScoredBook> heap = new PriorityQueue<>(
                Comparator.comparingDouble(ScoredBook::score).reversed());

        for (Book book : bookRepository.findAvailable()) {
            if (alreadyRead.contains(book.getIsbn())) continue;
            double score = genreScore.getOrDefault(normalise(book.getGenre()), 0.0);
            // Slight recency bonus: newer books score marginally higher on ties
            score += (book.getPublicationYear() / 10_000.0);
            if (score > 0) {
                heap.offer(new ScoredBook(book, score));
            }
        }

        // --- Step 5: drain top-N from heap ---
        List<Book> recommendations = new ArrayList<>();
        while (!heap.isEmpty() && recommendations.size() < limit) {
            recommendations.add(heap.poll().book());
        }

        log.info(String.format("Recommendations for patron=%s: %d books",
                patron.getPatronId(), recommendations.size()));
        return recommendations;
    }

    private String normalise(String genre) {
        return genre == null ? "unknown" : genre.trim().toLowerCase();
    }

    /** Simple value record pairing a book with its computed score. */
    private record ScoredBook(Book book, double score) {}
}
