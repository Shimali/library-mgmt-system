package com.library.facade;

import com.library.model.*;
import com.library.notification.*;
import com.library.pattern.*;
import com.library.recommendation.RecommendationService;
import com.library.repository.*;
import com.library.service.BookService;
import com.library.service.BranchService;
import com.library.service.LendingService;
import com.library.service.PatronService;

import java.util.List;

/**
 * LibrarySystem is the top-level Facade that wires together all repositories,
 * services, and infrastructure components.
 *
 * Clients (e.g. a CLI, REST controller, or test) interact with the system through
 * this single, coherent API rather than talking to individual services directly.
 *
 * Design patterns in use:
 *  - Facade        : this class
 *  - Factory       : LibraryEntityFactory
 *  - Observer      : NotificationService + observers
 *  - Strategy      : BookSearchStrategy implementations
 *  - Singleton     : NotificationService
 *  - Repository    : *Repository interfaces + InMemory* implementations
 */
public class LibrarySystem {

    // --- Infrastructure ---
    private final NotificationService notificationService;

    // --- Repositories ---
    private final BookRepository       bookRepository;
    private final PatronRepository     patronRepository;
    private final LoanRepository       loanRepository;
    private final ReservationRepository reservationRepository;

    // --- Services ---
    public final BookService bookService;
    public final PatronService patronService;
    public final LendingService lendingService;
    public final BranchService branchService;
    public final RecommendationService recommendationService;

    // --- Search strategies (pre-built for convenience) ---
    private final BookSearchStrategy isbnSearch   = new IsbnSearchStrategy();
    private final BookSearchStrategy titleSearch  = new TitleSearchStrategy();
    private final BookSearchStrategy authorSearch = new AuthorSearchStrategy();

    public LibrarySystem() {
        // 1. Notification infrastructure
        notificationService = NotificationService.getInstance();
        notificationService.subscribe(new LoggingObserver());
        notificationService.subscribe(new EmailNotificationObserver());

        // 2. Repositories
        bookRepository       = new InMemoryBookRepository();
        patronRepository     = new InMemoryPatronRepository();
        loanRepository       = new LoanRepository();
        reservationRepository= new ReservationRepository();

        // 3. Services (constructor injection — satisfies DIP)
        bookService    = new BookService(bookRepository);
        patronService  = new PatronService(patronRepository);
        lendingService = new LendingService(bookService, patronService,
                loanRepository, reservationRepository, notificationService);
        branchService  = new BranchService(notificationService);
        recommendationService = new RecommendationService(bookRepository);
    }

    // ============================================================ BOOKS ====

    public Book addBook(String isbn, String title, String author, int year, String genre) {
        return bookService.addBook(isbn, title, author, year, genre);
    }

    public void removeBook(String isbn)        { bookService.removeBook(isbn); }

    public Book updateBook(String isbn, String title, String author, Integer year, String genre) {
        return bookService.updateBook(isbn, title, author, year, genre);
    }

    public List<Book> searchByIsbn(String isbn)        { return bookService.search(isbn, isbnSearch); }
    public List<Book> searchByTitle(String title)      { return bookService.search(title, titleSearch); }
    public List<Book> searchByAuthor(String author)    { return bookService.search(author, authorSearch); }
    public List<Book> listAvailableBooks()             { return bookService.findAvailable(); }
    public List<Book> listAllBooks()                   { return bookService.findAll(); }

    // =========================================================== PATRONS ====

    public Patron registerPatron(String name, String email, String phone) {
        return patronService.registerPatron(name, email, phone);
    }

    public Patron registerPatron(String id, String name, String email, String phone) {
        return patronService.registerPatron(id, name, email, phone);
    }

    public Patron updatePatron(String id, String name, String email, String phone) {
        return patronService.updatePatron(id, name, email, phone);
    }

    public List<Patron> listAllPatrons()               { return patronService.findAll(); }

    // =========================================================== LENDING ====

    public LoanRecord checkOut(String isbn, String patronId, String branchId) {
        return lendingService.checkOut(isbn, patronId, branchId);
    }

    public void returnBook(String isbn)                { lendingService.returnBook(isbn); }

    public void reserveBook(String isbn, String patronId) {
        lendingService.reserveBook(isbn, patronId);
    }

    public void cancelReservation(String isbn, String patronId) {
        lendingService.cancelReservation(isbn, patronId);
    }

    public List<LoanRecord> activeLoansFor(String patronId) {
        return lendingService.getActiveLoansForPatron(patronId);
    }

    public List<LoanRecord> allLoans()                 { return lendingService.getAllLoans(); }

    // =========================================================== BRANCHES ====

    public Branch addBranch(String id, String name, String address) {
        return branchService.addBranch(id, name, address);
    }

    public void addBookToBranch(String branchId, Book book) {
        branchService.addBookToBranch(branchId, book);
    }

    public void transferBook(String isbn, String fromBranch, String toBranch) {
        branchService.transferBook(isbn, fromBranch, toBranch);
    }

    // ====================================================== RECOMMENDATIONS ====

    public List<Book> getRecommendations(String patronId, int limit) {
        Patron patron = patronService.getPatronOrThrow(patronId);
        return recommendationService.recommend(patron, limit);
    }
}
