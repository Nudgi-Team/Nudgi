package io.github.Nudgi.ui.listeners;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;

/**
 * A container for interfaces and records representing input events.
 * Also acts as the base interface for responders of an InputListener.
 * @see OnInputListener
 */
public sealed interface InputResponder {
    sealed interface HandledResponder<T extends Record> extends InputResponder {
        /**
         * Responds to this event, then returns whether the event is 
         * {@link com.badlogic.gdx.scenes.scene2d.Event#handle() handled}.
         * @param event the event's information, differing depending on the event.
         * @return {@code true} if this event should be considered handled.
         */
        boolean respond(T event);
    }

    sealed interface AutoHandledResponder<T extends Record> extends InputResponder {
        /**
         * Responds to this event. The event is always considered
         * {@link com.badlogic.gdx.scenes.scene2d.Event#handle() handled}.
         * @param event the event's information, differing depending on the event.
         */
        void respond(T event);
    }

    @FunctionalInterface non-sealed interface MouseEnter    extends AutoHandledResponder<MouseTransitionEvent> {}
    @FunctionalInterface non-sealed interface MouseExit     extends AutoHandledResponder<MouseTransitionEvent> {}
    @FunctionalInterface non-sealed interface TouchUp       extends AutoHandledResponder<TouchTransitionEvent> {}
    @FunctionalInterface non-sealed interface TouchDragged  extends AutoHandledResponder<TouchDraggedEvent>    {}
    @FunctionalInterface non-sealed interface KeyUp         extends HandledResponder<KeyTransitionEvent>       {}
    @FunctionalInterface non-sealed interface KeyTyped      extends HandledResponder<KeyTypedEvent>            {}
    @FunctionalInterface non-sealed interface KeyDown       extends HandledResponder<KeyTransitionEvent>       {} 
    @FunctionalInterface non-sealed interface MouseMoved    extends HandledResponder<MouseMovedEvent>          {}
    @FunctionalInterface non-sealed interface MouseScrolled extends HandledResponder<MouseScrolledEvent>       {}
    @FunctionalInterface non-sealed interface TouchDown     extends HandledResponder<TouchTransitionEvent>     {}

    record MouseTransitionEvent(InputEvent event, float x, float y, int pointer, Actor onActor) {}
    record KeyTransitionEvent(InputEvent event, int keycode) {}
    record KeyTypedEvent(InputEvent event, char character) {}
    record MouseMovedEvent(InputEvent event, float x, float y) {}
    record MouseScrolledEvent(InputEvent event, float x, float y, float amountX, float amountY) {}
    record TouchTransitionEvent(InputEvent event, float x, float y, int pointer, int button) {}
    record TouchDraggedEvent(InputEvent event, float x, float y, int pointer) {}
}

