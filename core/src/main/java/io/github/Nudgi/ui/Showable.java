package io.github.Nudgi.ui;


/**
 * Represents something that can be shown on screen.
 * Generally used for UI elements.
 */
@FunctionalInterface 
public interface Showable {
    /**
     * Shows this UI element, making it visible on screen.
     */
    void show();
}
