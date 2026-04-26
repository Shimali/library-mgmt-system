package com.library.service;

import com.library.exception.BookNotAvailableException;
import com.library.exception.BookNotFoundException;
import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.notification.NotificationEvent;
import com.library.notification.NotificationService;
import com.library.pattern.LibraryEntityFactory;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * LendingService orchestrates checkout, return, and reservation workflows.
 *
 * Uses:
 *  - NotificationService (Observer pattern) to broadcast events.
 *  - BookService / PatronService for domain lookups.
 *  - LoanRepository & ReservationRepository for state tracking.
 */
public class LendingService {

    private static final Logger log = Logger.getLogger(LendingService.class.getName());

    private final BookService          bookService;
    private final PatronService        patronService;
    private final LoanRepository       loanRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationService  notificationService;

    public LendingService(BookService bookService,
                          PatronService patronService,
                          LoanRepository loanRepository,
                          ReservationRepository reservationRepository,
                          NotificationService notificationService) {
        this.bookService           = bookService;
        this.patronService         = patronService;
        this.loanRepository        = loanRepository;
        this.reservationRepository = reservationRepository;
        this.notificationService   = notificationService;
    }

    // ---------------------------------------------------------- Checkout ---

    /**
     * Checks out a book to a patron at a given branch.
     *
     * @throws BookNotAvailableException if book is borrowed or reserved by another patron
     */
    public LoanRecord checkOut(String isbn, String patronId, String branchId) {
        Book   book   = bookService.getBookOrThrow(isbn);
        Patron patron = patronService.getPatronOrThrow(patronId);

        if (!book.isAvailable()) {
            throw new BookNotAvailableException(isbn);
        }

        // If there's a reservation queue, only the next-in-line patron may check out
        if (reservationRepository.hasQueue(isbn)) {
            String nextPatron = reservationRepository.peekNextPatron(isbn).orElse(null);
            if (nextPatron != null && !nextPatron.equals(patronId)) {
                throw new BookNotAvailableException(
                        isbn + " — reserved by another patron (" + nextPatron + ")");
            }
            // Consume reservation
            reservationRepository.pollNextPatron(isbn);
            patron.removeReservation(isbn);
        }

        book.setStatus(Book.BookStatus.BORROWED);

        String     loanId = LibraryEntityFactory.generateLoanId();
        LoanRecord record = new LoanRecord(loanId, patronId, book, branchId);
        loanRepository.save(record);
        patron.addLoanRecord(record);

        log.info(String.format("Checkout: %s → patron=%s [loan=%s]", isbn, patronId, loanId));
        notificationService.publish(
                NotificationEvent.EventType.BOOK_CHECKED_OUT,
                String.format("You checked out '%s'.", book.getTitle()),
                patronId);

        return record;
    }

    // ------------------------------------------------------------ Return ---

    /**
     * Processes a book return. If there's a reservation queue, notifies the next patron.
     */
    public void returnBook(String isbn) {
        Book book = bookService.getBookOrThrow(isbn);

        LoanRecord record = loanRepository.findActiveByIsbn(isbn)
                .orElseThrow(() -> new IllegalStateException(
                        "No active loan found for ISBN: " + isbn));

        record.markReturned();
        book.setStatus(Book.BookStatus.AVAILABLE);

        log.info(String.format("Return: %s [loan=%s]", isbn, record.getLoanId()));
        notificationService.publish(
                NotificationEvent.EventType.BOOK_RETURNED,
                String.format("'%s' has been returned.", book.getTitle()),
                record.getPatronId());

        // Notify next patron in reservation queue
        reservationRepository.peekNextPatron(isbn).ifPresent(nextPatronId -> {
            notificationService.publish(
                    NotificationEvent.EventType.RESERVATION_READY,
                    String.format("'%s' is now available for your reservation!", book.getTitle()),
                    nextPatronId);
        });
    }

    // ------------------------------------------------------- Reservation ---

    /**
     * Reserve a book for a patron. The book must currently be unavailable.
     */
    public void reserveBook(String isbn, String patronId) {
        Book   book   = bookService.getBookOrThrow(isbn);
        Patron patron = patronService.getPatronOrThrow(patronId);

        if (book.isAvailable()) {
            throw new IllegalStateException(
                    "Book " + isbn + " is available — check it out directly instead of reserving.");
        }
        if (patron.hasReservation(isbn)) {
            throw new IllegalStateException("Patron already has a reservation for ISBN: " + isbn);
        }

        reservationRepository.addReservation(isbn, patronId);
        patron.addReservation(isbn);

        log.info(String.format("Reserved: %s for patron=%s (queue=%d)",
                isbn, patronId, reservationRepository.queueSize(isbn)));
        notificationService.publish(
                NotificationEvent.EventType.BOOK_RESERVED,
                String.format("You are #%d in queue for '%s'.",
                        reservationRepository.queueSize(isbn), book.getTitle()),
                patronId);
    }

    /** Cancel a reservation. */
    public void cancelReservation(String isbn, String patronId) {
        Patron patron = patronService.getPatronOrThrow(patronId);
        reservationRepository.cancelReservation(isbn, patronId);
        patron.removeReservation(isbn);
        log.info(String.format("Reservation cancelled: %s for patron=%s", isbn, patronId));
    }

    // ------------------------------------------------------ Query helpers ---

    public List<LoanRecord> getActiveLoansForPatron(String patronId) {
        patronService.getPatronOrThrow(patronId); // validate
        return loanRepository.findActiveByPatron(patronId);
    }

    public List<LoanRecord> getAllLoans() {
        return loanRepository.findAll();
    }

    public int getReservationQueueSize(String isbn) {
        return reservationRepository.queueSize(isbn);
    }
}
