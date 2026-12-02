package io.github.Nudgi.entities;


import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;
import io.github.Nudgi.Board;


import java.util.List;
import java.util.Random;


public class Enemy extends Entity<Image> implements Disposable {
    private static Vector2 imageOffset = Vector2.Zero.cpy();
    private final int enemyID;

    /**
     * Constructs a new enemy with its own {@link Image}.
     *
     * @param x       the position of the Image's bottom left corner.
     * @param y
     * @param width   the width of the Image.
     * @param height  the height of the Image.
     * @param enemyID a unique identifier for this instance.
     */
    public Enemy(float x, float y, float width, float height, int enemyID, String pathToTexture) {
        super(new Image());
        getActor().setDrawable(new TextureRegionDrawable(new Texture(pathToTexture)));
        Image enemyImage = (Image) getActor();
        setPosition(new Vector2(x, y));
        enemyImage.setWidth(width);
        enemyImage.setHeight(height);
        this.enemyID = enemyID;
    }


    public static void setPositionOffset(Vector2 offset) {
        imageOffset = offset;
    }


    @Override
    public void setPosition(Vector2 v) {
        super.setPosition(v.add(imageOffset));
    }


    @Override
    public String toString() {
        return "Enemy: " + getID();
    }


    public int getID() {
        return enemyID;
    }


    public void move(Board board){
        List<Vector2> tiles =
                board.getAdjacentPositions(board.getEnemyPosition(this), true);

        if (tiles.isEmpty()) {
            System.out.println("Enemy " + getID() + " has no valid moves");
            return;
        }

        Random random = new Random();

        Vector2 newPos = tiles.get(random.nextInt(tiles.size()));
        board.moveEnemy(this, newPos);
    }

    @Override
    public void dispose() {

    }
}
