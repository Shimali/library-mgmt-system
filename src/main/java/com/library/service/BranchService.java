package com.library.service;

import com.library.exception.BookNotFoundException;
import com.library.exception.BranchNotFoundException;
import com.library.model.Book;
import com.library.model.Branch;
import com.library.notification.NotificationEvent;
import com.library.notification.NotificationService;

import java.util.*;
import java.util.logging.Logger;

/**
 * BranchService manages multiple library branches and inter-branch book transfers.
 */
public class BranchService {

    private static final Logger log = Logger.getLogger(BranchService.class.getName());

    private final Map<String, Branch> branches = new LinkedHashMap<>();
    private final NotificationService notificationService;

    public BranchService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // ------------------------------------------------------------ Branches ---

    public Branch addBranch(String branchId, String name, String address) {
        Branch branch = new Branch(branchId, name, address);
        branches.put(branchId, branch);
        log.info("Added branch: " + branch);
        return branch;
    }

    public Branch getBranchOrThrow(String branchId) {
        return Optional.ofNullable(branches.get(branchId))
                .orElseThrow(() -> new BranchNotFoundException(branchId));
    }

    public Collection<Branch> getAllBranches() {
        return Collections.unmodifiableCollection(branches.values());
    }

    // ------------------------------------------------------------ Inventory ---

    public void addBookToBranch(String branchId, Book book) {
        Branch branch = getBranchOrThrow(branchId);
        branch.addBook(book);
        log.info(String.format("Added '%s' to branch '%s'", book.getTitle(), branch.getName()));
    }

    // ----------------------------------------------------------- Transfers ---

    /**
     * Transfer a book from one branch to another.
     * The book must be AVAILABLE (not currently borrowed).
     */
    public void transferBook(String isbn, String fromBranchId, String toBranchId) {
        Branch from = getBranchOrThrow(fromBranchId);
        Branch to   = getBranchOrThrow(toBranchId);

        Book book = from.getInventory().stream()
                .filter(b -> b.getIsbn().equals(isbn))
                .findFirst()
                .orElseThrow(() -> new BookNotFoundException(isbn));

        if (!book.isAvailable()) {
            throw new IllegalStateException(
                    "Cannot transfer borrowed book: " + isbn);
        }

        book.setStatus(Book.BookStatus.TRANSFERRED);
        from.removeBook(book);
        book.setStatus(Book.BookStatus.AVAILABLE);
        to.addBook(book);

        log.info(String.format("Transferred '%s' from '%s' to '%s'",
                book.getTitle(), from.getName(), to.getName()));
        notificationService.publish(
                NotificationEvent.EventType.BOOK_TRANSFERRED,
                String.format("'%s' transferred from %s to %s.",
                        book.getTitle(), from.getName(), to.getName()),
                null);
    }
}
