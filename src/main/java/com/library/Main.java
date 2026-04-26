package com.library;

import com.library.model.*;
import com.library.facade.LibrarySystem;

import java.util.List;
import java.util.logging.*;

/**
 * Entry-point demonstrating every feature of the Library Management System.
 *
 * Run:  javac -d out $(find src -name "*.java")
 *        java -cp out com.library.Main
 */
public class Main {

    private static final Logger log = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {

        // ── Simple console-friendly logging ─────────────────────────────────
        Logger root = Logger.getLogger("");
        root.setLevel(Level.INFO);
        for (Handler h : root.getHandlers()) {
            h.setFormatter(new SimpleFormatter());
            h.setLevel(Level.INFO);
        }

        LibrarySystem lib = new LibrarySystem();

        section("1 ─ Add Branches");
        Branch central = lib.addBranch("B1", "Central Library",   "1 Main St");
        Branch east    = lib.addBranch("B2", "East Branch",       "99 East Ave");
        System.out.println("Branches: " + central + ", " + east);

        section("2 ─ Add Books");
        Book b1 = lib.addBook("978-0-06-112008-4", "To Kill a Mockingbird", "Harper Lee",        1960, "Fiction");
        Book b2 = lib.addBook("978-0-7432-7356-5", "1984",                  "George Orwell",     1949, "Dystopian");
        Book b3 = lib.addBook("978-0-14-028329-7", "Animal Farm",           "George Orwell",     1945, "Dystopian");
        Book b4 = lib.addBook("978-0-06-093546-9", "To Kill a Mockingbird (Large Print)", "Harper Lee", 1960, "Fiction");
        Book b5 = lib.addBook("978-0-7432-7357-2", "Brave New World",       "Aldous Huxley",     1932, "Dystopian");

        lib.addBookToBranch("B1", b1);
        lib.addBookToBranch("B1", b2);
        lib.addBookToBranch("B1", b3);
        lib.addBookToBranch("B2", b4);
        lib.addBookToBranch("B2", b5);

        section("3 ─ Register Patrons");
        Patron alice = lib.registerPatron("P001", "Alice Smith",  "alice@example.com",  "555-0101");
        Patron bob   = lib.registerPatron("P002", "Bob Jones",    "bob@example.com",    "555-0102");
        Patron carol = lib.registerPatron("P003", "Carol White",  "carol@example.com",  "555-0103");
        System.out.println("Patrons: " + alice + ", " + bob + ", " + carol);

        section("4 ─ Search Books");
        print("By author 'Orwell':",      lib.searchByAuthor("Orwell"));
        print("By title 'Kill':",         lib.searchByTitle("Kill"));
        print("By ISBN (exact):",         lib.searchByIsbn("978-0-7432-7356-5"));

        section("5 ─ Checkout");
        LoanRecord loan1 = lib.checkOut(b1.getIsbn(), alice.getPatronId(), "B1");
        LoanRecord loan2 = lib.checkOut(b2.getIsbn(), bob.getPatronId(),   "B1");
        System.out.println("Loan 1: " + loan1);
        System.out.println("Loan 2: " + loan2);

        section("6 ─ Inventory after checkout");
        System.out.println("Available books: " + lib.listAvailableBooks().size()
                + " / " + lib.listAllBooks().size());

        section("7 ─ Reservation (Carol reserves 1984 while Bob has it)");
        lib.reserveBook(b2.getIsbn(), carol.getPatronId());
        System.out.println("Queue size for 1984: " + lib.lendingService.getReservationQueueSize(b2.getIsbn()));

        section("8 ─ Return book → triggers reservation-ready notification");
        lib.returnBook(b2.getIsbn());   // Observer fires email to Carol

        section("9 ─ Carol checks out her reserved book");
        LoanRecord loan3 = lib.checkOut(b2.getIsbn(), carol.getPatronId(), "B1");
        System.out.println("Carol's loan: " + loan3);

        section("10 ─ Active loans for patrons");
        System.out.println("Alice's active loans: " + lib.activeLoansFor(alice.getPatronId()));
        System.out.println("Bob's active loans:   " + lib.activeLoansFor(bob.getPatronId()));
        System.out.println("Carol's active loans: " + lib.activeLoansFor(carol.getPatronId()));

        section("11 ─ Inter-branch book transfer");
        lib.transferBook(b3.getIsbn(), "B1", "B2");
        System.out.println("Animal Farm now at: " + b3.getBranchId());

        section("12 ─ Update book & patron");
        lib.updateBook(b5.getIsbn(), "Brave New World (Revised)", null, null, null);
        lib.updatePatron(alice.getPatronId(), null, "alice.new@example.com", null);
        System.out.println("Updated book:   " + b5);
        System.out.println("Updated patron: " + alice);

        section("13 ─ Recommendations (cold start — Alice has no history yet)");
        List<Book> aliceRecs = lib.getRecommendations(alice.getPatronId(), 3);
        System.out.println("Recommendations for Alice: " + aliceRecs);

        section("14 ─ Recommendations after Alice returns book and has history");
        lib.returnBook(b1.getIsbn()); // Alice returns 'To Kill a Mockingbird' (Fiction)
        alice.addPreferredGenre("Fiction");
        alice.addPreferredGenre("Dystopian");
        List<Book> aliceRecs2 = lib.getRecommendations(alice.getPatronId(), 3);
        System.out.println("Recommendations for Alice (with history): " + aliceRecs2);

        section("15 ─ Full loan history");
        lib.allLoans().forEach(System.out::println);
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private static void section(String title) {
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.printf( "║  %-40s║%n", title);
        System.out.println("╚══════════════════════════════════════════╝");
    }

    private static void print(String label, List<Book> books) {
        System.out.println(label);
        books.forEach(b -> System.out.println("  " + b));
    }
}
