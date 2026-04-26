package com.library.service;

import com.library.exception.PatronNotFoundException;
import com.library.model.Patron;
import com.library.pattern.LibraryEntityFactory;
import com.library.repository.PatronRepository;

import java.util.List;
import java.util.logging.Logger;

/**
 * PatronService manages patron lifecycle: registration, updates, and retrieval.
 */
public class PatronService {

    private static final Logger log = Logger.getLogger(PatronService.class.getName());

    private final PatronRepository patronRepository;

    public PatronService(PatronRepository patronRepository) {
        this.patronRepository = patronRepository;
    }

    public Patron registerPatron(String name, String email, String phone) {
        Patron patron = LibraryEntityFactory.createPatron(name, email, phone);
        patronRepository.save(patron);
        log.info("Registered patron: " + patron);
        return patron;
    }

    public Patron registerPatron(String patronId, String name, String email, String phone) {
        Patron patron = LibraryEntityFactory.createPatron(patronId, name, email, phone);
        patronRepository.save(patron);
        log.info("Registered patron: " + patron);
        return patron;
    }

    public Patron updatePatron(String patronId, String newName, String newEmail, String newPhone) {
        Patron patron = getPatronOrThrow(patronId);
        if (newName  != null) patron.setName(newName);
        if (newEmail != null) patron.setEmail(newEmail);
        if (newPhone != null) patron.setPhone(newPhone);
        patronRepository.save(patron);
        log.info("Updated patron: " + patron);
        return patron;
    }

    public void removePatron(String patronId) {
        getPatronOrThrow(patronId);
        patronRepository.delete(patronId);
        log.info("Removed patron: " + patronId);
    }

    public List<Patron> findAll()                     { return patronRepository.findAll(); }
    public List<Patron> findByName(String fragment)   { return patronRepository.findByName(fragment); }

    public Patron getPatronOrThrow(String patronId) {
        return patronRepository.findById(patronId)
                .orElseThrow(() -> new PatronNotFoundException(patronId));
    }
}
