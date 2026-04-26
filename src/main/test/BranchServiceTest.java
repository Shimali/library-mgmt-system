import com.library.exception.BookNotFoundException;
import com.library.exception.BranchNotFoundException;
import com.library.model.Book;
import com.library.model.Branch;
import com.library.notification.NotificationService;
import com.library.repository.InMemoryBookRepository;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BranchService")
class BranchServiceTest {

    private BranchService branchService;
    private BookService   bookService;

    @BeforeEach
    void setUp() {
        branchService = new BranchService(new NotificationService());
        bookService   = new BookService(new InMemoryBookRepository());
    }

    @Nested
    @DisplayName("addBranch")
    class AddBranch {

        @Test
        @DisplayName("creates and stores a branch")
        void createsBranch() {
            Branch b = branchService.addBranch("B1", "Central", "1 Main St");

            assertNotNull(b);
            assertEquals("B1", b.getBranchId());
            assertEquals("Central", b.getName());
        }

        @Test
        @DisplayName("throws on blank branch ID")
        void throwsOnBlankId() {
            assertThrows(IllegalArgumentException.class,
                    () -> branchService.addBranch("  ", "Name", "Addr"));
        }

        @Test
        @DisplayName("throws on blank name")
        void throwsOnBlankName() {
            assertThrows(IllegalArgumentException.class,
                    () -> branchService.addBranch("B1", "", "Addr"));
        }

        @Test
        @DisplayName("throws BranchNotFoundException for unknown branch")
        void throwsForUnknownBranch() {
            assertThrows(BranchNotFoundException.class,
                    () -> branchService.getBranchOrThrow("GHOST"));
        }
    }

    @Nested
    @DisplayName("addBookToBranch")
    class AddBookToBranch {

        @Test
        @DisplayName("stamps branchId on the book")
        void stampsBranchId() {
            branchService.addBranch("B1", "Central", "");
            Book book = bookService.addBook("978-1", "Title", "Author", 2000, "G");
            branchService.addBookToBranch("B1", book);

            assertEquals("B1", book.getBranchId());
            assertEquals(1, branchService.getBranchOrThrow("B1").getInventory().size());
        }
    }

    @Nested
    @DisplayName("transferBook")
    class TransferBook {

        @Test
        @DisplayName("moves book from source to destination branch")
        void transfersSuccessfully() {
            branchService.addBranch("B1", "Central", "");
            branchService.addBranch("B2", "East",    "");

            Book book = bookService.addBook("978-1", "Title", "Author", 2000, "G");
            branchService.addBookToBranch("B1", book);

            branchService.transferBook("978-1", "B1", "B2");

            assertEquals("B2", book.getBranchId());
            assertTrue(branchService.getBranchOrThrow("B1").getInventory().isEmpty());
            assertEquals(1, branchService.getBranchOrThrow("B2").getInventory().size());
        }

        @Test
        @DisplayName("throws when book is not in source branch")
        void throwsWhenBookNotInSource() {
            branchService.addBranch("B1", "Central", "");
            branchService.addBranch("B2", "East",    "");

            assertThrows(BookNotFoundException.class,
                    () -> branchService.transferBook("978-NOPE", "B1", "B2"));
        }

        @Test
        @DisplayName("throws when book is currently borrowed")
        void throwsWhenBookBorrowed() {
            branchService.addBranch("B1", "Central", "");
            branchService.addBranch("B2", "East",    "");

            Book book = bookService.addBook("978-1", "Title", "Author", 2000, "G");
            branchService.addBookToBranch("B1", book);
            book.setStatus(Book.BookStatus.BORROWED);

            assertThrows(IllegalStateException.class,
                    () -> branchService.transferBook("978-1", "B1", "B2"));
        }

        @Test
        @DisplayName("throws BranchNotFoundException for unknown destination")
        void throwsForUnknownDestination() {
            branchService.addBranch("B1", "Central", "");
            Book book = bookService.addBook("978-1", "Title", "Author", 2000, "G");
            branchService.addBookToBranch("B1", book);

            assertThrows(BranchNotFoundException.class,
                    () -> branchService.transferBook("978-1", "B1", "GHOST"));
        }
    }
}
