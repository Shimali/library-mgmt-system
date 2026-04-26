# Library Management System
Library Management System helps librarians manage books, patrons, and lending processes efficiently.

## Table of Contents
1. [Architecture Overview](#1-architecture-overview)
2. [Package Structure](#2-package-structure)
3. [Domain Model](#3-domain-model)
4. [Design Patterns](#4-design-patterns)
5. [SOLID Principles](#5-solid-principles)
6. [OOP Concepts](#6-oop-concepts)
7. [Java Collections Usage](#7-java-collections-usage)
8. [Service Layer Walkthrough](#8-service-layer-walkthrough)
9. [Extension Features](#9-extension-features)
10. [How to Build & Run](#10-how-to-build--run)

---

## 1. Architecture Overview

The system is organised into **five horizontal layers**, each with a single concern:

```
┌─────────────────────────────────────────────────────────┐
│                    Main / LibrarySystem                 │  ← Facade / Entry-point
├───────────────┬───────────────┬───────────────┬─────────┤
│  BookService  │ PatronService │ LendingService│ Branch  │  ← Service Layer
│               │               │               │ Service │
├───────────────┴───────────────┴───────────────┴─────────┤
│  BookRepository  PatronRepository  LoanRepository  ...  │  ← Repository Layer
├─────────────────────────────────────────────────────────┤
│   Book   Patron   LoanRecord   Branch   (value objects) │  ← Domain Model
├─────────────────────────────────────────────────────────┤
│   NotificationService  RecommendationService  Patterns  │  ← Cross-cutting
└─────────────────────────────────────────────────────────┘
```

### Architecture Diagram

![Library Management System — Architecture Diagram](./library_system_architecture.svg)

**Key architectural decisions:**
- Services depend on **interfaces** (not concrete classes) → Dependency Inversion.
- All object creation goes through **LibraryEntityFactory** → single place to change ID strategies.
- Events flow through **NotificationService** (Observer) → services don't know who listens.
- The **LibrarySystem** facade hides internal wiring from callers.

---

## 2. Package Structure

```
com.library
├── LibrarySystem.java              ← Facade: single public API
├── Main.java                       ← Demo driver
│
├── model/
│   ├── Book.java                   ← Core entity
│   ├── Patron.java                 ← Core entity
│   ├── LoanRecord.java             ← Value object (immutable after return)
│   └── Branch.java                 ← Aggregate root for branch inventory
│
├── exception/
│   ├── BookNotFoundException.java
│   ├── BookNotAvailableException.java
│   ├── PatronNotFoundException.java
│   └── BranchNotFoundException.java
│
├── repository/
│   ├── BookRepository.java         ← Interface
│   ├── InMemoryBookRepository.java ← Concrete implementation
│   ├── PatronRepository.java       ← Interface
│   ├── InMemoryPatronRepository.java
│   ├── LoanRepository.java         ← Concrete (no interface needed yet)
│   └── ReservationRepository.java  ← Manages FIFO reservation queues
│
├── service/
│   ├── BookService.java            ← CRUD + search delegation
│   ├── PatronService.java          ← Registration & profile management
│   ├── LendingService.java         ← Checkout / return / reservation
│   └── BranchService.java          ← Multi-branch + transfer
│
├── pattern/
│   ├── BookSearchStrategy.java     ← Strategy interface
│   ├── IsbnSearchStrategy.java     ← Concrete strategy
│   ├── TitleSearchStrategy.java    ← Concrete strategy
│   ├── AuthorSearchStrategy.java   ← Concrete strategy
│   └── LibraryEntityFactory.java   ← Factory
│
├── notification/
│   ├── LibraryEventObserver.java   ← Observer interface
│   ├── NotificationEvent.java      ← Event value object
│   ├── NotificationService.java    ← Observable / Subject (Singleton)
│   ├── LoggingObserver.java        ← Concrete observer
│   └── EmailNotificationObserver.java ← Concrete observer
│
└── recommendation/
    └── RecommendationService.java  ← Genre-weighted recommendation engine
```

---

## 3. Domain Model

### Book
| Field           | Type        | Notes                                 |
|-----------------|-------------|---------------------------------------|
| isbn            | String      | **Immutable** — real-world identifier |
| title           | String      | Mutable                               |
| author          | String      | Mutable                               |
| publicationYear | int         | Validated: 0 ≤ year ≤ currentYear     |
| genre           | String      | Used by recommendation engine         |
| status          | BookStatus  | AVAILABLE / BORROWED / RESERVED / TRANSFERRED |
| branchId        | String      | Which branch holds this copy          |

`Book.equals()` / `hashCode()` are based solely on **ISBN** — two Book objects with the same ISBN are the same book regardless of other fields.

### Patron
| Field               | Type              | Notes                          |
|---------------------|-------------------|--------------------------------|
| patronId            | String            | **Immutable** auto-generated   |
| name / email / phone| String            | Mutable                        |
| borrowingHistory    | List\<LoanRecord\>| Append-only via addLoanRecord  |
| activeReservations  | List\<String\>    | ISBNs of currently reserved    |
| preferredGenres     | List\<String\>    | Explicit hints to recommender  |

### LoanRecord (Value Object)
Captures a single loan lifecycle — checkout date, book details, and (once returned) the return date. Designed to be effectively immutable after `markReturned()` is called.

### Branch
An aggregate that owns a `List<Book>` inventory. `addBook()` automatically stamps `book.setBranchId()` to maintain the ownership invariant.

---

## 4. Design Patterns

### 4.1 Observer Pattern
**Files:** `NotificationService`, `LibraryEventObserver`, `LoggingObserver`, `EmailNotificationObserver`

```
         publish(event)
LendingService ──────────► NotificationService (Subject)
                                    │
                    ┌───────────────┼───────────────┐
                    ▼               ▼               ▼
             LoggingObserver  EmailObserver   (future: SMS)
```

- `NotificationService` is a **Singleton** with a list of registered observers.
- Services call `notificationService.publish(...)` — they have **zero knowledge** of who receives the event.
- New notification channels (SMS, push notification) are added by implementing `LibraryEventObserver` and registering — no existing code changes.
- `EmailNotificationObserver` only acts on `RESERVATION_READY` and `OVERDUE_WARNING` events, demonstrating **selective filtering**.

### 4.2 Strategy Pattern
**Files:** `BookSearchStrategy`, `IsbnSearchStrategy`, `TitleSearchStrategy`, `AuthorSearchStrategy`

```java
// Caller selects algorithm at runtime — zero if/switch logic
List<Book> results = bookService.search("Orwell", new AuthorSearchStrategy());
List<Book> results = bookService.search("978-...", new IsbnSearchStrategy());
```

- Each strategy is a **stateless, swappable algorithm** encapsulated in its own class.
- Adding "search by genre" or "fuzzy full-text search" means adding one new class — existing code is untouched (Open/Closed Principle).

### 4.3 Factory Pattern
**File:** `LibraryEntityFactory`

- Centralises ID generation logic (`AtomicLong` + `UUID` for uniqueness).
- Ensures all `Patron` objects get valid IDs without callers managing counters.
- If the ID strategy changes (e.g. UUID-only, or database sequences), only the factory changes.

### 4.4 Repository Pattern
**Files:** `BookRepository` (interface) + `InMemoryBookRepository` (implementation), same for Patron.

- Services depend only on the `BookRepository` interface.
- Swapping to a JDBC or JPA implementation requires **only** replacing the concrete class in `LibrarySystem` — zero service-layer changes.

### 4.5 Facade Pattern
**File:** `LibrarySystem`

- Presents a single, simple surface over the complex multi-service internals.
- Clients (`Main`, tests, REST controllers) never need to `new` repositories or wire services manually.

### 4.6 Singleton Pattern
**File:** `NotificationService`

- One notification hub per JVM instance: `NotificationService.getInstance()`.
- All services share the same observer list — ensures no events are lost.

---

## 5. SOLID Principles

### S — Single Responsibility
Every class has exactly one reason to change:
- `Book` → book data representation
- `LendingService` → checkout/return/reservation logic
- `LibraryEntityFactory` → object creation and ID generation
- `ReservationRepository` → FIFO queue management

### O — Open / Closed
- **Search strategies** are open for extension (add `GenreSearchStrategy`) and closed for modification — `BookService.search()` never changes.
- **Notification observers** can be added without modifying `NotificationService`.

### L — Liskov Substitution
- `InMemoryBookRepository` is substitutable for any `BookRepository` reference without breaking callers — it fully satisfies the interface contract.

### I — Interface Segregation
- `BookRepository` and `PatronRepository` are separate interfaces rather than one monolithic `Repository<T>`.
- `LibraryEventObserver` exposes only `onEvent()` — observers aren't forced to implement methods they don't need.

### D — Dependency Inversion
- `BookService(BookRepository)` — depends on the abstraction.
- `LendingService(BookService, PatronService, LoanRepository, ...)` — all dependencies injected via constructor.
- `LibrarySystem` is the **only** place that `new`s concrete implementations.

---

## 6. OOP Concepts

### Encapsulation
- All model fields are `private`; controlled via getters/setters with validation.
- `Patron.getBorrowingHistory()` returns an **unmodifiable view** — callers cannot corrupt internal state.
- `Book.isbn` has no setter — truly immutable after construction.

### Abstraction
- `BookRepository` and `PatronRepository` are interfaces that hide whether data lives in memory, a file, or a database.
- `BookSearchStrategy` abstracts away the search algorithm entirely.

### Inheritance
- All exception classes extend `RuntimeException` (unchecked), allowing callers to handle them selectively without mandatory try-catch.

### Polymorphism
- `bookService.search(query, strategy)` — the same method call produces different behaviours depending on which `BookSearchStrategy` implementation is passed.
- Observer dispatch in `NotificationService` calls `observer.onEvent(event)` polymorphically across `LoggingObserver` and `EmailNotificationObserver`.

---

## 7. Java Collections Usage

| Collection                     | Where                           | Why                                             |
|--------------------------------|---------------------------------|-------------------------------------------------|
| `LinkedHashMap<String, Book>`  | `InMemoryBookRepository`        | O(1) ISBN lookup; preserves insertion order     |
| `LinkedHashMap<String, Branch>`| `BranchService`                 | Ordered branch listing                          |
| `ArrayList<Book>`              | `Branch.inventory`, results     | Ordered, index-accessible, typical use-case     |
| `ArrayList<LoanRecord>`        | `Patron.borrowingHistory`       | Sequential append + stream queries              |
| `ArrayDeque<String>`           | `ReservationRepository.queues`  | O(1) enqueue/dequeue for FIFO reservation queue |
| `Map<String, Deque<String>>`   | `ReservationRepository`         | One queue per ISBN                              |
| `PriorityQueue<ScoredBook>`    | `RecommendationService`         | Max-heap for O(n log k) top-N extraction        |
| `Set<String>`                  | `RecommendationService`         | O(1) "already read" exclusion                   |
| `Collections.unmodifiableList` | `Patron`, `Branch`              | Defensive copies to prevent external mutation   |

---

## 8. Service Layer Walkthrough

### Checkout Flow
```
checkOut(isbn, patronId, branchId)
  │
  ├─ BookService.getBookOrThrow(isbn)        → Book  (throws if not found)
  ├─ PatronService.getPatronOrThrow(patronId)→ Patron (throws if not found)
  ├─ book.isAvailable() ?                    → throws BookNotAvailableException
  ├─ reservationRepository.hasQueue(isbn)?
  │    └─ next patron ≠ this patron?         → throws (reserved for someone else)
  │    └─ pollNextPatron()                   → consume reservation
  ├─ book.setStatus(BORROWED)
  ├─ LoanRecord created via Factory
  ├─ loanRepository.save(record)
  ├─ patron.addLoanRecord(record)
  └─ notificationService.publish(BOOK_CHECKED_OUT, ...)
```

### Return + Reservation Notification Flow
```
returnBook(isbn)
  │
  ├─ loanRepository.findActiveByIsbn(isbn)   → LoanRecord
  ├─ record.markReturned()
  ├─ book.setStatus(AVAILABLE)
  ├─ notificationService.publish(BOOK_RETURNED, ...)
  └─ reservationRepository.peekNextPatron(isbn)
       └─ if present → publish(RESERVATION_READY, ..., nextPatronId)
                           └─ EmailNotificationObserver sends email to next patron
```

---

## 9. Extension Features

### Multi-Branch Support (`BranchService`)
- Each `Branch` owns its inventory `List<Book>`.
- `transferBook(isbn, fromId, toId)` validates availability, removes from source, adds to destination, and fires a `BOOK_TRANSFERRED` event.
- Books carry a `branchId` field so any query can filter by location.

### Reservation System (`ReservationRepository` + `LendingService`)
- Per-ISBN `ArrayDeque<String>` maintains strict FIFO ordering.
- On `checkOut`, if a queue exists for the ISBN, only the **head patron** may check it out.
- On `returnBook`, the system automatically peeks at the next-in-queue and fires `RESERVATION_READY` via the Observer chain — which triggers `EmailNotificationObserver`.

### Recommendation System (`RecommendationService`)
Algorithm steps:
1. Build a **genre-frequency map** from the patron's full borrowing history.
2. **Double-weight** genres in the patron's `preferredGenres` list.
3. Score every **available, unread** book against the map.
4. Apply a small **recency bonus** (`publicationYear / 10000`) for tie-breaking.
5. Use a **max-heap (`PriorityQueue`)** to extract top-N in O(n log k) time.
6. **Cold start**: if the patron has no history, return the newest available books.

---

## 10. How to Build & Run

### Prerequisites
- JDK 17 or later (uses records, `List.of`, `Map.of`)

### Compile & Run
```bash
find src -name "*.java" | xargs javac --release 17 -d out
java -cp out com.library.Main
```

### Expected Output (abridged)
```
╔══════════════════════════════════════════╗
║  1 ─ Add Branches                        ║
╚══════════════════════════════════════════╝
Branches: Branch{id='B1', name='Central Library', books=0}, ...

╔══════════════════════════════════════════╗
║  5 ─ Checkout                            ║
╚══════════════════════════════════════════╝
[NOTIFICATION][BOOK_CHECKED_OUT] You checked out 'To Kill a Mockingbird'. (patron=P001)

╔══════════════════════════════════════════╗
║  8 ─ Return book → triggers reservation  ║
╚══════════════════════════════════════════╝
[EMAIL -> patron=P003] Subject: Library Alert | Body: '1984' is now available!
```

---

## Design Summary Table

| Requirement                    | Solution                                          |
|-------------------------------|---------------------------------------------------|
| Book CRUD                      | `BookService` + `BookRepository`                  |
| Search by title/author/ISBN    | Strategy Pattern (`BookSearchStrategy` impls)     |
| Patron management              | `PatronService` + `PatronRepository`              |
| Borrowing history              | `LoanRecord` list on `Patron`                     |
| Checkout / Return              | `LendingService.checkOut()` / `returnBook()`      |
| Inventory tracking             | `Book.status` enum + repository queries           |
| Multi-branch                   | `Branch` aggregate + `BranchService`              |
| Book transfer                  | `BranchService.transferBook()`                    |
| Reservation system             | `ReservationRepository` (FIFO deque per ISBN)     |
| Availability notifications     | Observer Pattern (`NotificationService`)          |
| Recommendation engine          | Genre-weighted scoring + PriorityQueue top-N      |
| Logging                        | `java.util.logging` throughout all services       |
| OOP                            | Encapsulation, inheritance, abstraction, poly     |
| SOLID                          | Constructor DI, interfaces, segregated repos      |
| Design Patterns (≥2)           | Observer, Strategy, Factory, Repository, Facade   |
