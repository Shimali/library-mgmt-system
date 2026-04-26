package com.library.notification;

/**
 * Observer interface (part of the Observer design pattern).
 * Any class that wants to receive library events implements this.
 */
public interface LibraryEventObserver {
    void onEvent(NotificationEvent event);
}
