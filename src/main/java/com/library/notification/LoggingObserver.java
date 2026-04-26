package com.library.notification;

import java.util.logging.Logger;

/**
 * Concrete observer: logs every event to the application logger.
 */
public class LoggingObserver implements LibraryEventObserver {

    private static final Logger log = Logger.getLogger(LoggingObserver.class.getName());

    @Override
    public void onEvent(NotificationEvent event) {
        log.info(String.format("[NOTIFICATION][%s] %s (patron=%s)",
                event.getEventType(), event.getMessage(), event.getRecipientPatronId()));
    }
}
