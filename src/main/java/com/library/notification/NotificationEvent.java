package com.library.notification;

/**
 * Value object describing a library notification event.
 * Passed to all registered observers when something notable happens.
 */
public class NotificationEvent {

    public enum EventType {
        BOOK_CHECKED_OUT,
        BOOK_RETURNED,
        BOOK_RESERVED,
        RESERVATION_READY,    // Book is now available for a patron who reserved it
        BOOK_TRANSFERRED,
        OVERDUE_WARNING
    }

    private final EventType eventType;
    private final String    message;
    private final String    recipientPatronId;  // may be null for broadcast events

    public NotificationEvent(EventType eventType, String message, String recipientPatronId) {
        this.eventType         = eventType;
        this.message           = message;
        this.recipientPatronId = recipientPatronId;
    }

    public EventType getEventType()         { return eventType; }
    public String    getMessage()           { return message; }
    public String    getRecipientPatronId() { return recipientPatronId; }

    @Override
    public String toString() {
        return String.format("[%s] %s", eventType, message);
    }
}
