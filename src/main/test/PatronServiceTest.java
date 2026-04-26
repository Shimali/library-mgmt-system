import com.library.exception.PatronNotFoundException;
import com.library.model.Patron;
import com.library.repository.InMemoryPatronRepository;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PatronService")
class PatronServiceTest {

    private PatronService patronService;

    @BeforeEach
    void setUp() {
        patronService = new PatronService(new InMemoryPatronRepository());
    }

    // ──────────────────────────────────────── register ─────────────────────

    @Nested
    @DisplayName("registerPatron")
    class Register {

        @Test
        @DisplayName("auto-generates a unique patron ID")
        void autoGeneratesId() {
            Patron p1 = patronService.registerPatron("Alice", "alice@example.com", "555-0101");
            Patron p2 = patronService.registerPatron("Bob",   "bob@example.com",   "555-0102");

            assertNotNull(p1.getPatronId());
            assertNotNull(p2.getPatronId());
            assertNotEquals(p1.getPatronId(), p2.getPatronId());
        }

        @Test
        @DisplayName("accepts a caller-supplied ID")
        void acceptsSuppliedId() {
            Patron p = patronService.registerPatron("CUSTOM-99", "Alice", "alice@example.com", "555");
            assertEquals("CUSTOM-99", p.getPatronId());
        }

        @Test
        @DisplayName("throws on blank name")
        void throwsOnBlankName() {
            assertThrows(IllegalArgumentException.class,
                    () -> patronService.registerPatron("  ", "alice@example.com", "555"));
        }

        @Test
        @DisplayName("throws on invalid email (no @)")
        void throwsOnInvalidEmail() {
            assertThrows(IllegalArgumentException.class,
                    () -> patronService.registerPatron("Alice", "not-an-email", "555"));
        }
    }

    // ──────────────────────────────────────── update ───────────────────────

    @Nested
    @DisplayName("updatePatron")
    class Update {

        @Test
        @DisplayName("updates only the supplied fields, leaves others unchanged")
        void partialUpdate() {
            Patron p = patronService.registerPatron("Alice", "alice@example.com", "555-0101");
            patronService.updatePatron(p.getPatronId(), "Alice Smith", null, "555-9999");

            assertEquals("Alice Smith", p.getName());
            assertEquals("alice@example.com", p.getEmail()); // unchanged
            assertEquals("555-9999", p.getPhone());
        }

        @Test
        @DisplayName("throws PatronNotFoundException for unknown ID")
        void throwsForUnknownId() {
            assertThrows(PatronNotFoundException.class,
                    () -> patronService.updatePatron("GHOST", "X", null, null));
        }
    }

    // ──────────────────────────────────────── find ─────────────────────────

    @Nested
    @DisplayName("findByName")
    class FindByName {

        @Test
        @DisplayName("matches partial name, case-insensitive")
        void partialCaseInsensitiveMatch() {
            patronService.registerPatron("Alice Smith", "a@a.com", "1");
            patronService.registerPatron("Bob Jones",   "b@b.com", "2");

            List<Patron> results = patronService.findByName("alice");
            assertEquals(1, results.size());
            assertEquals("Alice Smith", results.get(0).getName());
        }

        @Test
        @DisplayName("returns empty list when no match")
        void returnsEmptyOnNoMatch() {
            patronService.registerPatron("Alice", "a@a.com", "1");
            assertTrue(patronService.findByName("zzz").isEmpty());
        }
    }

    // ──────────────────────────────────────── remove ───────────────────────

    @Test
    @DisplayName("removePatron — removes existing patron")
    void removePatron() {
        Patron p = patronService.registerPatron("Alice", "a@a.com", "1");
        patronService.removePatron(p.getPatronId());
        assertTrue(patronService.findAll().isEmpty());
    }

    @Test
    @DisplayName("removePatron — throws for unknown ID")
    void removePatronUnknown() {
        assertThrows(PatronNotFoundException.class, () -> patronService.removePatron("NOPE"));
    }
}
