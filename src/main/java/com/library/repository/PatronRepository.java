package com.library.repository;

import com.library.model.Patron;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Abstraction for Patron persistence.
 */
public interface PatronRepository {
    void   save(Patron patron);
    void   delete(String patronId);
    Optional<Patron> findById(String patronId);
    List<Patron>     findAll();
    List<Patron>     findByName(String nameFragment);
}
