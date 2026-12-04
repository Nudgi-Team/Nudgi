package io.github.Nudgi.entities;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

/**
 * Represents a Shift arrow on the board.
 * @deprecated This class is solely a wrapper to bind the {@link ShiftID} to
 * an Entity. With Entity being removed, this class no longer serves a purpose.
 * See {@link ShiftID} for the state representation of this class, and {@link BoardUI}
 * for the UI representation.
 */
@Deprecated(forRemoval=true)
@SuppressWarnings("removal")
public class ShiftArrow extends Entity<Image> {
    private static final Texture arrowTexture = new Texture("Arrow.png");

    private final ShiftID id;

    @Deprecated(forRemoval=true)
    public ShiftArrow(ShiftID id) {
        super(new Image(arrowTexture));
        this.id = id;
    }

    @Deprecated(forRemoval=true)
    public ShiftID getID() {
        return id;
    }

    @Deprecated(forRemoval=true)
    @Override 
    public String toString() {
        return "Shift arrow with id " + id;
    }
}
