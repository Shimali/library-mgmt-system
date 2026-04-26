import com.library.exception.BookNotFoundException;
import com.library.model.Book;
import com.library.pattern.AuthorSearchStrategy;
import com.library.pattern.IsbnSearchStrategy;
import com.library.pattern.TitleSearchStrategy;
import com.library.repository.InMemoryBookRepository;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BookService")
class BookServiceTest {

    private BookService bookService;

    @BeforeEach
    void setUp() {
        bookService = new BookService(new InMemoryBookRepository());
    }

    // ──────────────────────────────────────── add ──────────────────────────

    @Nested
    @DisplayName("addBook")
    class AddBook {

        @Test
        @DisplayName("stores a book and returns it with AVAILABLE status")
        void addsBookSuccessfully() {
            Book book = bookService.addBook("978-1", "Clean Code", "Robert Martin", 2008, "Tech");

            assertNotNull(book);
            assertEquals("978-1", book.getIsbn());
            assertEquals("Clean Code", book.getTitle());
            assertEquals(Book.BookStatus.AVAILABLE, book.getStatus());
        }

        @Test
        @DisplayName("throws when ISBN is blank")
        void throwsOnBlankIsbn() {
            assertThrows(IllegalArgumentException.class,
                    () -> bookService.addBook("", "Title", "Author", 2000, "Genre"));
        }

        @Test
        @DisplayName("throws when title is blank")
        void throwsOnBlankTitle() {
            assertThrows(IllegalArgumentException.class,
                    () -> bookService.addBook("978-1", "  ", "Author", 2000, "Genre"));
        }

        @Test
        @DisplayName("allows null genre — defaults to 'Unknown'")
        void nullGenreDefaultsToUnknown() {
            Book book = bookService.addBook("978-2", "Title", "Author", 2000, null);
            assertEquals("Unknown", book.getGenre());
        }
    }

    // ──────────────────────────────────────── remove ───────────────────────

    @Nested
    @DisplayName("removeBook")
    class RemoveBook {

        @Test
        @DisplayName("removes an existing book")
        void removesExistingBook() {
            bookService.addBook("978-1", "Clean Code", "Robert Martin", 2008, "Tech");
            bookService.removeBook("978-1");

            assertTrue(bookService.findAll().isEmpty());
        }

        @Test
        @DisplayName("throws BookNotFoundException for unknown ISBN")
        void throwsForUnknownIsbn() {
            assertThrows(BookNotFoundException.class, () -> bookService.removeBook("NOPE"));
        }
    }

    // ──────────────────────────────────────── update ───────────────────────

    @Nested
    @DisplayName("updateBook")
    class UpdateBook {

        @Test
        @DisplayName("updates only the supplied fields")
        void updatesPartialFields() {
            bookService.addBook("978-1", "Old Title", "Author", 2000, "Fiction");
            Book updated = bookService.updateBook("978-1", "New Title", null, null, null);

            assertEquals("New Title", updated.getTitle());
            assertEquals("Author", updated.getAuthor()); // unchanged
        }

        @Test
        @DisplayName("throws when book does not exist")
        void throwsForMissingBook() {
            assertThrows(BookNotFoundException.class,
                    () -> bookService.updateBook("GHOST", "X", null, null, null));
        }
    }

    // ──────────────────────────────────────── search ───────────────────────

    @Nested
    @DisplayName("search — Strategy Pattern")
    class Search {

        @BeforeEach
        void seed() {
            bookService.addBook("978-1", "The Pragmatic Programmer", "David Thomas", 1999, "Tech");
            bookService.addBook("978-2", "Clean Code",              "Robert Martin", 2008, "Tech");
            bookService.addBook("978-3", "Design Patterns",         "Gang of Four",  1994, "Tech");
        }

        @Test
        @DisplayName("ISBN strategy returns exact match")
        void isbnStrategyExactMatch() {
            List<Book> results = bookService.search("978-2", new IsbnSearchStrategy());
            assertEquals(1, results.size());
            assertEquals("Clean Code", results.get(0).getTitle());
        }

        @Test
        @DisplayName("ISBN strategy returns empty list for unknown ISBN")
        void isbnStrategyNoMatch() {
            List<Book> results = bookService.search("000-0", new IsbnSearchStrategy());
            assertTrue(results.isEmpty());
        }

        @Test
        @DisplayName("title strategy matches partial, case-insensitive")
        void titleStrategyPartialMatch() {
            List<Book> results = bookService.search("pragma", new TitleSearchStrategy());
            assertEquals(1, results.size());
            assertEquals("The Pragmatic Programmer", results.get(0).getTitle());
        }

        @Test
        @DisplayName("author strategy matches partial, case-insensitive")
        void authorStrategyPartialMatch() {
            List<Book> results = bookService.search("martin", new AuthorSearchStrategy());
            assertEquals(1, results.size());
            assertEquals("Robert Martin", results.get(0).getAuthor());
        }

        @Test
        @DisplayName("title strategy returns multiple matches")
        void titleStrategyMultipleMatches() {
            bookService.addBook("978-4", "Patterns of Enterprise", "Fowler", 2002, "Tech");
            List<Book> results = bookService.search("pattern", new TitleSearchStrategy());
            assertEquals(2, results.size());
        }
    }

    // ──────────────────────────────────────── availability ─────────────────

    @Nested
    @DisplayName("findAvailable")
    class FindAvailable {

        @Test
        @DisplayName("returns only AVAILABLE books")
        void returnsOnlyAvailableBooks() {
            Book b1 = bookService.addBook("978-1", "Book A", "Author", 2000, "G");
            Book b2 = bookService.addBook("978-2", "Book B", "Author", 2001, "G");
            b1.setStatus(Book.BookStatus.BORROWED);

            List<Book> available = bookService.findAvailable();
            assertEquals(1, available.size());
            assertEquals("978-2", available.get(0).getIsbn());
        }
    }
}
