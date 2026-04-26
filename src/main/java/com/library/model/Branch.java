package com.library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a physical library branch.
 * Holds its own inventory of books.
 */
public class Branch {

    private final String     branchId;
    private       String     name;
    private       String     address;
    private final List<Book> inventory;

    public Branch(String branchId, String name, String address) {
        if (branchId == null || branchId.isBlank()) throw new IllegalArgumentException("Branch ID cannot be blank");
        if (name == null || name.isBlank())         throw new IllegalArgumentException("Branch name cannot be blank");

        this.branchId  = branchId.trim();
        this.name      = name.trim();
        this.address   = address != null ? address.trim() : "";
        this.inventory = new ArrayList<>();
    }

    // --- Getters ---
    public String     getBranchId() { return branchId; }
    public String     getName()     { return name; }
    public String     getAddress()  { return address; }
    public List<Book> getInventory(){ return Collections.unmodifiableList(inventory); }

    // --- Setters ---
    public void setName(String name)       { this.name    = name; }
    public void setAddress(String address) { this.address = address; }

    // --- Inventory ops ---
    public void addBook(Book book)    {
        book.setBranchId(branchId);
        inventory.add(book);
    }
    public boolean removeBook(Book book) { return inventory.remove(book); }

    public long availableCount() {
        return inventory.stream().filter(Book::isAvailable).count();
    }

    @Override
    public String toString() {
        return String.format("Branch{id='%s', name='%s', books=%d}", branchId, name, inventory.size());
    }
}
