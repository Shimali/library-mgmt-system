import com.library.exception.BookNotAvailableException;
import com.library.exception.BookNotFoundException;
import com.library.exception.PatronNotFoundException;
import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.notification.NotificationService;
import com.library.repository.*;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LendingService")
class LendingServiceTest {

    private BookService    bookService;
    private PatronService  patronService;
    private LendingService lendingService;

    // Test doubles for capturing events
    private CapturingObserver observer;

    @BeforeEach
    void setUp() {
        bookService    = new BookService(new InMemoryBookRepository());
        patronService  = new PatronService(new InMemoryPatronRepository());

        LoanRepository        loanRepo        = new LoanRepository();
        ReservationRepository reservationRepo = new ReservationRepository();
        NotificationService   notifService    = new NotificationService();

        observer = new CapturingObserver();
        notifService.subscribe(observer);

        lendingService = new LendingService(
                bookService, patronService, loanRepo, reservationRepo, notifService);
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private Book   book(String isbn)   { return bookService.addBook(isbn, "Title-" + isbn, "Author", 2000, "Fiction"); }
    private Patron patron(String id)   { return patronService.registerPatron(id, "Name-" + id, id + "@x.com", ""); }

    // ──────────────────────────────────────── checkout ─────────────────────

    @Nested
    @DisplayName("checkOut")
    class CheckOut {

        @Test
        @DisplayName("marks book as BORROWED and creates a loan record")
        void successfulCheckout() {
            Book   b = book("978-1");
            Patron p = patron("P001");

            LoanRecord loan = lendingService.checkOut(b.getIsbn(), p.getPatronId(), "B1");

            assertEquals(Book.BookStatus.BORROWED, b.getStatus());
            assertNotNull(loan.getLoanId());
            assertEquals(b.getIsbn(), loan.getIsbn());
            assertEquals(p.getPatronId(), loan.getPatronId());
            assertFalse(loan.isReturned());
        }

        @Test
        @DisplayName("adds loan record to patron's borrowing history")
        void addsToPatronHistory() {
            Book   b = book("978-1");
            Patron p = patron("P001");

            lendingService.checkOut(b.getIsbn(), p.getPatronId(), "B1");

            assertEquals(1, p.getBorrowingHistory().size());
        }

        @Test
        @DisplayName("publishes BOOK_CHECKED_OUT event")
        void publishesCheckedOutEvent() {
            lendingService.checkOut(book("978-1").getIsbn(), patron("P001").getPatronId(), "B1");

            assertTrue(observer.hasEvent(com.library.notification.NotificationEvent.EventType.BOOK_CHECKED_OUT));
        }

        @Test
        @DisplayName("throws BookNotAvailableException when book is already borrowed")
        void throwsWhenAlreadyBorrowed() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");

            assertThrows(BookNotAvailableException.class,
                    () -> lendingService.checkOut(b.getIsbn(), p2.getPatronId(), "B1"));
        }

        @Test
        @DisplayName("throws BookNotFoundException for unknown ISBN")
        void throwsForUnknownBook() {
            Patron p = patron("P001");
            assertThrows(BookNotFoundException.class,
                    () -> lendingService.checkOut("GHOST", p.getPatronId(), "B1"));
        }

        @Test
        @DisplayName("throws PatronNotFoundException for unknown patron")
        void throwsForUnknownPatron() {
            Book b = book("978-1");
            assertThrows(PatronNotFoundException.class,
                    () -> lendingService.checkOut(b.getIsbn(), "GHOST", "B1"));
        }

        @Test
        @DisplayName("same patron can check out multiple different books")
        void multipleBooksSamePatron() {
            Patron p  = patron("P001");
            Book   b1 = book("978-1");
            Book   b2 = book("978-2");

            lendingService.checkOut(b1.getIsbn(), p.getPatronId(), "B1");
            lendingService.checkOut(b2.getIsbn(), p.getPatronId(), "B1");

            assertEquals(2, lendingService.getActiveLoansForPatron(p.getPatronId()).size());
        }
    }

    // ──────────────────────────────────────── return ───────────────────────

    @Nested
    @DisplayName("returnBook")
    class ReturnBook {

        @Test
        @DisplayName("marks book AVAILABLE and loan as returned")
        void successfulReturn() {
            Book   b = book("978-1");
            Patron p = patron("P001");

            lendingService.checkOut(b.getIsbn(), p.getPatronId(), "B1");
            lendingService.returnBook(b.getIsbn());

            assertEquals(Book.BookStatus.AVAILABLE, b.getStatus());
            assertTrue(p.getBorrowingHistory().get(0).isReturned());
        }

        @Test
        @DisplayName("publishes BOOK_RETURNED event")
        void publishesReturnedEvent() {
            Book   b = book("978-1");
            Patron p = patron("P001");
            lendingService.checkOut(b.getIsbn(), p.getPatronId(), "B1");
            lendingService.returnBook(b.getIsbn());

            assertTrue(observer.hasEvent(com.library.notification.NotificationEvent.EventType.BOOK_RETURNED));
        }

        @Test
        @DisplayName("book can be checked out again after return")
        void canCheckOutAfterReturn() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.returnBook(b.getIsbn());

            assertDoesNotThrow(() -> lendingService.checkOut(b.getIsbn(), p2.getPatronId(), "B1"));
        }

        @Test
        @DisplayName("throws IllegalStateException when no active loan exists")
        void throwsWhenNoActiveLoan() {
            book("978-1");
            assertThrows(IllegalStateException.class, () -> lendingService.returnBook("978-1"));
        }
    }

    // ──────────────────────────────────────── reservation ──────────────────

    @Nested
    @DisplayName("reserveBook")
    class Reserve {

        @Test
        @DisplayName("adds patron to reservation queue")
        void addsToQueue() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.reserveBook(b.getIsbn(), p2.getPatronId());

            assertEquals(1, lendingService.getReservationQueueSize(b.getIsbn()));
            assertTrue(p2.hasReservation(b.getIsbn()));
        }

        @Test
        @DisplayName("FIFO — notifies first-in-queue patron when book is returned")
        void notifiesNextPatronOnReturn() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");
            Patron p3 = patron("P003");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.reserveBook(b.getIsbn(), p2.getPatronId());
            lendingService.reserveBook(b.getIsbn(), p3.getPatronId());

            lendingService.returnBook(b.getIsbn());

            // RESERVATION_READY should be fired for p2 (first in queue)
            assertTrue(observer.hasEventForPatron(
                    com.library.notification.NotificationEvent.EventType.RESERVATION_READY,
                    p2.getPatronId()));
        }

        @Test
        @DisplayName("only the next-in-queue patron may check out a reserved book")
        void onlyQueuedPatronCanCheckOut() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001"); // initial borrower
            Patron p2 = patron("P002"); // reserved — should be next
            Patron p3 = patron("P003"); // random patron, not in queue

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.reserveBook(b.getIsbn(), p2.getPatronId());
            lendingService.returnBook(b.getIsbn());

            // p3 tries to sneak in — should be blocked
            assertThrows(BookNotAvailableException.class,
                    () -> lendingService.checkOut(b.getIsbn(), p3.getPatronId(), "B1"));

            // p2 should succeed
            assertDoesNotThrow(() -> lendingService.checkOut(b.getIsbn(), p2.getPatronId(), "B1"));
        }

        @Test
        @DisplayName("throws when reserving an available book (should check out instead)")
        void throwsOnAvailableBook() {
            Book   b = book("978-1");
            Patron p = patron("P001");

            assertThrows(IllegalStateException.class,
                    () -> lendingService.reserveBook(b.getIsbn(), p.getPatronId()));
        }

        @Test
        @DisplayName("throws when patron already has a reservation for the same ISBN")
        void throwsOnDuplicateReservation() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.reserveBook(b.getIsbn(), p2.getPatronId());

            assertThrows(IllegalStateException.class,
                    () -> lendingService.reserveBook(b.getIsbn(), p2.getPatronId()));
        }
    }

    // ──────────────────────────────────────── cancel reservation ───────────

    @Nested
    @DisplayName("cancelReservation")
    class CancelReservation {

        @Test
        @DisplayName("removes patron from queue and their reservation list")
        void cancelsSuccessfully() {
            Book   b  = book("978-1");
            Patron p1 = patron("P001");
            Patron p2 = patron("P002");

            lendingService.checkOut(b.getIsbn(), p1.getPatronId(), "B1");
            lendingService.reserveBook(b.getIsbn(), p2.getPatronId());

            lendingService.cancelReservation(b.getIsbn(), p2.getPatronId());

            assertEquals(0, lendingService.getReservationQueueSize(b.getIsbn()));
            assertFalse(p2.hasReservation(b.getIsbn()));
        }
    }

    // ──────────────────────────────────────── active loans ─────────────────

    @Test
    @DisplayName("getActiveLoansForPatron — returns only unreturned loans")
    void activeLoansExcludeReturned() {
        Book   b1 = book("978-1");
        Book   b2 = book("978-2");
        Patron p  = patron("P001");

        lendingService.checkOut(b1.getIsbn(), p.getPatronId(), "B1");
        lendingService.checkOut(b2.getIsbn(), p.getPatronId(), "B1");
        lendingService.returnBook(b1.getIsbn());

        List<LoanRecord> active = lendingService.getActiveLoansForPatron(p.getPatronId());
        assertEquals(1, active.size());
        assertEquals(b2.getIsbn(), active.get(0).getIsbn());
    }

    // ──────────────────────────────────────── test double ──────────────────

    /** Simple observer that captures all published events for assertions. */
    static class CapturingObserver implements com.library.notification.LibraryEventObserver {
        private final List<com.library.notification.NotificationEvent> events = new java.util.ArrayList<>();

        @Override
        public void onEvent(com.library.notification.NotificationEvent event) {
            events.add(event);
        }

        boolean hasEvent(com.library.notification.NotificationEvent.EventType type) {
            return events.stream().anyMatch(e -> e.getEventType() == type);
        }

        boolean hasEventForPatron(com.library.notification.NotificationEvent.EventType type, String patronId) {
            return events.stream().anyMatch(e -> e.getEventType() == type
                    && patronId.equals(e.getRecipientPatronId()));
        }
    }
}
