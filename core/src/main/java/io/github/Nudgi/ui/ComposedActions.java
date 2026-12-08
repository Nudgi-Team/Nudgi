package io.github.Nudgi.ui;

import com.badlogic.gdx.scenes.scene2d.Action;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.*;

public final class ComposedActions {
    private ComposedActions() {}

    private static Action getFlickerAction(float delay, boolean start) {
        return forever(sequence(
            delay(delay, visible(start)),
            delay(delay, visible(!start))
        ));
    }
    
    /**
     * Returns an action that, beginning with invisible, continuously flickers the actor
     * between invisible and visible states, separated by delay.
     * @param delay the time between each transition, in seconds.
     * @return the Flicker action.
     * @see #alternateFlicker(float)
     */
    public static Action flicker(float delay) {
        return getFlickerAction(delay, false);
    }

    /**
     * Similar to {@link #flicker(float)}, except it begins with visible.
     * Useful for alternating between two separate sprites.
     * @param delay the time between each transition, in seconds.
     * @return the Alternate Flicker action.
     */
    public static Action alternateFlicker(float delay) {
        return getFlickerAction(delay, true);
    }

    /**
     * Returns an array of Actions with each causing the correspond Actor
     * to continuously appear for {@code timeBetweenTransition} seconds, followed by
     * disappearing for {@code timeBetweenTransition * (numActors - 1)} seconds.
     * <p>
     * An initial offset before the repeating flicker effect kicks in is calculated based on
     * {@code numActors}, such that if each of these actions are placed on separate actors,
     * only one of them will remain on screen at a time.
     * <p>
     * All actions start by making their Actor invisible, waiting for their offset to expire,
     * then making them visible, before entering the repeating flicker loop.
     * @param timeBetweenTransition the time each actor should spend visible, in seconds.
     * @param numActors The amount of Actors involved in the flicker sequence.
     * @return An array of Actions with length {@code numActors} that perform
     * an offset flickering effect.
     */
    public static Action[] multiFlicker(float timeBetweenTransition, int numActors) {
        Action[] results = new Action[numActors];
        for (int i = 0; i < results.length; i++) {
            Action flicker = sequence(
                delay(timeBetweenTransition, visible(false)),
                delay(timeBetweenTransition * (numActors - 1), visible(true))
            );
            results[i] = sequence(
                visible(false),
                delay(timeBetweenTransition * i, visible(true)),
                forever(flicker)
            );
        }
        return results;
    }
}
