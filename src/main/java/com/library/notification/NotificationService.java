package com.library.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Central notification hub (Observable / Subject in Observer pattern).
 *
 * Services publish events here; observers (email sender, SMS gateway, logger, etc.)
 * receive them without the publisher needing to know the details.
 *
 * This is a Singleton — one hub per application instance.
 */
public class NotificationService {

    private static final Logger log = Logger.getLogger(NotificationService.class.getName());

    // Singleton
    private static final NotificationService INSTANCE = new NotificationService();
    private NotificationService() {}
    public static NotificationService getInstance() { return INSTANCE; }

    private final List<LibraryEventObserver> observers = new ArrayList<>();

    // --- Observer registration ---
    public void subscribe(LibraryEventObserver observer)   { observers.add(observer); }
    public void unsubscribe(LibraryEventObserver observer) { observers.remove(observer); }

    /** Publish an event to all registered observers. */
    public void publish(NotificationEvent event) {
        log.info("EVENT: " + event);
        for (LibraryEventObserver observer : observers) {
            try {
                observer.onEvent(event);
            } catch (Exception ex) {
                log.warning("Observer failed to process event: " + ex.getMessage());
            }
        }
    }

    /** Convenience factory method. */
    public void publish(NotificationEvent.EventType type, String message, String patronId) {
        publish(new NotificationEvent(type, message, patronId));
    }
}
