package com.library.notification;

import java.util.logging.Logger;

/**
 * Concrete observer: simulates sending an email for key events.
 * In a real system this would call an email API (SendGrid, SES, etc.).
 */
public class EmailNotificationObserver implements LibraryEventObserver {

    private static final Logger log = Logger.getLogger(EmailNotificationObserver.class.getName());

    // Only certain event types warrant an email
    @Override
    public void onEvent(NotificationEvent event) {
        switch (event.getEventType()) {
            case RESERVATION_READY:
            case OVERDUE_WARNING:
                sendEmail(event);
                break;
            default:
                // Other events don't trigger emails
                break;
        }
    }

    private void sendEmail(NotificationEvent event) {
        // Simulated — replace with real SMTP / API call
        log.info(String.format("[EMAIL -> patron=%s] Subject: Library Alert | Body: %s",
                event.getRecipientPatronId(), event.getMessage()));
    }
}
