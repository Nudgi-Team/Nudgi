package io.github.Nudgi.ui.game;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.*;
import static io.github.Nudgi.ui.StageManager.STAGE;
import static java.util.function.Predicate.not;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;

import io.github.Nudgi.entities.PowerUp;
import io.github.Nudgi.entities.ShiftID;
import io.github.Nudgi.entities.TreasureManager;
import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.board.Tile;
import io.github.Nudgi.entities.board.Tile.TransitionInfo;
import io.github.Nudgi.entities.board.Tile.TransitionInfo.*;
import io.github.Nudgi.entities.board.tileinfo.TileInfo;
import io.github.Nudgi.entities.enemy.Enemy;
import io.github.Nudgi.entities.enemy.EnemyType;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.ui.ComposedActions;
import io.github.Nudgi.ui.Showable;
import io.github.Nudgi.ui.UIService;
import io.github.Nudgi.ui.listeners.OnClickListener;
import io.github.Nudgi.util.Direction;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Interpolation;


public final class BoardUI implements Disposable, Showable {
    private final Texture highlight = new Texture("highlight.png");
    private final Texture arrowTexture = new Texture("Arrow.png");
    private final Texture powerTexture = new Texture("Powerup.png");
    private final Map<TileSprite, Texture> tileTextures = TileSprite.load();

    private final Map<Integer, Texture> playerTextures = new HashMap<>();
    {
        for (int i = 1; i <= 4; i++) {
            playerTextures.put(i, new Texture("Player" + i + ".png"));
        }
    }
    private final Map<EnemyType, Texture> enemyTextures = new HashMap<>();
    {
        for (var type: EnemyType.values()) {
            enemyTextures.put(type, new Texture(type.getTexturePath()));
        }
    }

    private final Board boardState;
    private final float tileSize;
    private final Vector2 position;

    private final Map<Tile, TileUI> tileUIElements = new HashMap<>();
    private final List<ArrowUI> arrowUIElements;
    private final List<Widget> treasureUIElements;
    private final List<Texture> treasureTextures = new ArrayList<>();
    private List<Tile> pendingSelection;

    public BoardUI(Board board, float boardSize, Vector2 basePosition) {


        boardState = board;
        // Keep all tiles square while still fitting on the screen
        Vector2 gridSize = board.getGridSize();
        tileSize = boardSize / Math.max(gridSize.x, gridSize.y);
        position = calcPosition(boardSize, basePosition, gridSize);
        arrowUIElements = builder(board.getArrows(), ArrowUI::new);
        treasureUIElements = builder(List.of(TreasureManager.getTreasureIDs()), this::createTreasureWidget);

        List<TileUI> tileUIs = builder(board.getTiles(), TileUI::new);
        tileUIs.forEach(ui -> tileUIElements.put(ui.tile(), ui));

        boardState.onTileMoved((info, edgeTile) ->
            tileUIElements.get(info.tile()).updatePos(info.pos(), edgeTile, true));
    }

    private Widget createTreasureWidget(int treasureKind) {
        FileHandle file = Gdx.files.internal("Treasures/treasure" + (treasureKind + 1) + ".png");
        if (!file.exists()) {
            return generateTreasureLabel(treasureKind);
        }

        Texture texture = new Texture(file);
        treasureTextures.add(texture);

        Image image = new Image(texture);
        image.setScaling(Scaling.fit); // don't stretch the art
        return image;
    }
    private static Label generateTreasureLabel(int treasureKind) {
        Label tLabel = UIService.createLabel("T" + (treasureKind+1));
        tLabel.setFontScale(0.35f);
        tLabel.setAlignment(Align.center);
        tLabel.setColor(Color.YELLOW);
        return tLabel;
    }

    private static <E, T> List<T> builder(List<E> startingElements, Function<E, T> build) {
        return startingElements.stream()
            .map(build)
            .collect(Collectors.toCollection(ArrayList::new));
    }

    private Vector2 calcPosition(float boardSize, Vector2 baseBoardPos, Vector2 gridSize) {
        // Keep board in the center of the screen
        float boardWidth  = tileSize * gridSize.x;
        float boardHeight = tileSize * gridSize.y;
        return new Vector2(
            baseBoardPos.x + (boardSize - boardWidth)  / 2f,
            baseBoardPos.y + (boardSize - boardHeight) / 2f
        );
    }

    /**
     * Returns an unmodifiable List containing all currently selected tiles.
     * These tiles show a highlight on the user's screen.
     * @return a List containing all selected tiles.
     */
    public List<Tile> getSelectedTiles() {
        return tileUIElements.values().stream()
            .filter(TileUI::isSelected)
            .map(TileUI::tile)
            .toList();
    }

    public void selectTiles(List<Tile> tiles) {
        if (tileUIElements.values().stream().anyMatch(TileUI::isAnimating)) {
            pendingSelection = List.copyOf(tiles);
            return;
        }

        pendingSelection = null;
        applySelection(tiles);
    }

    private void applySelection(List<Tile> tiles) {
        tiles.stream()
            .map(tileUIElements::get)
            .forEach(TileUI::select);
    }

    public void update() {
        if (pendingSelection == null || tileUIElements.values().stream().anyMatch(TileUI::isAnimating)) {
            return;
        }

        applySelection(pendingSelection);
        pendingSelection = null;
    }

    public void onTileClicked(IntConsumer action) {
        for (var tileUI : tileUIElements.values()) {
            tileUI.listener.switchAction(_1 -> action.accept(tileUI.tile.getID()));
        }
    }

    public void onArrowClicked(Consumer<ShiftID> action) {
        for (var arrowUI : arrowUIElements) {
            arrowUI.listener.switchAction(_1 -> action.accept(arrowUI.shiftArrowID));
        }
    }

    public void clearSelectedTiles() {
        pendingSelection = null;
        tileUIElements.values().forEach(TileUI::unselect);
    }

    @Override
    public void show() {
        tileUIElements.values().forEach(TileUI::show);
        arrowUIElements.forEach(ArrowUI::show);
    }

    @Override
    public void dispose() {
        highlight.dispose();
        arrowTexture.dispose();
        playerTextures.values().forEach(Texture::dispose);
        powerTexture.dispose();
        treasureTextures.forEach(Texture::dispose);
        enemyTextures.values().forEach(Texture::dispose);
        tileUIElements.clear();
        arrowUIElements.clear();
        treasureUIElements.clear();
    }

    /**
     * Converts a position on the board grid to a world position for rendering.
     * @param gridPos
     * @return the world position equivalent of the argument.
     */
    private Vector2 toWorldPos(Vector2 gridPos) {
        return gridPos.cpy().scl(tileSize).add(position);
    }

    private class TileUI implements Showable {
        static final float BASE_SPRITE_TIME = 0.8f;
        final Tile tile;

        final Stack tileGraphics = new Stack();
        final Image highlightedImage = new Image(highlight);
        final Image tileImage;
        final OnClickListener listener = new OnClickListener();

        final Entity<Image> playerImage = new Entity<>();
        final Entity<Image> powerUpImage = new Entity<>();
        final Entity<Widget> treasureImage = new Entity<>();
        final Map<EnemyType, Entity<Image>> enemyImages = new HashMap<>();
        {
            for (var type: EnemyType.values()) {
                enemyImages.put(type, new Entity<>());
            }
        }

        TileUI(TileInfo info) {
            tile = info.tile();
            tileImage = new Image();

            tile.onEntityTransition(this::handleEntityTransition);
            tile.onPathsChanged(this::updatePaths);

            tileGraphics.add(tileImage);
            tileGraphics.add(highlightedImage);
            tileGraphics.addListener(listener);

            tileGraphics.setWidth(tileSize);
            tileGraphics.setHeight(tileSize);

            updatePaths();
            tileImage.setScaling(Scaling.stretch);
            tileImage.setOrigin(tileSize/2, tileSize/2);
            tileImage.toBack();

            highlightedImage.setScaling(Scaling.stretch);
            highlightedImage.setVisible(false);

            tileGraphics.setTransform(true);
            tileGraphics.setOrigin(Align.center);
            updatePos(info.pos(), false, false);
        }

        Tile tile() {
            return tile;
        }


        void updatePos(Vector2 gridPos, boolean edgeTile, boolean animate) {
            Vector2 pos = toWorldPos(gridPos);

            if (!animate) {
                tileGraphics.setPosition(pos.x, pos.y);
                return;
            }

            tileGraphics.clearActions();

            if (edgeTile) {
                tileGraphics.toFront();

                tileGraphics.addAction(
                    sequence(
                        scaleTo(1.5f, 1.5f, 0.1f, Interpolation.sine),
                        moveTo(pos.x, pos.y, 0.25f, Interpolation.sine),
                        scaleTo(1f, 1f, 0.1f, Interpolation.sine)
                    )
                );
            } else {
                tileGraphics.addAction(
                    moveTo(pos.x, pos.y, 0.25f, Interpolation.sine)
                );
            }
        }

        void updatePaths() {
            tileImage.setDrawable(new TextureRegionDrawable(tileTextures.get(selectSprite())));
        }


        @Override
        public void show() {
            STAGE.addActor(tileGraphics);
        }

        boolean isSelected() {
            return highlightedImage.isVisible();
        }

        boolean isAnimating() {
            return tileGraphics.hasActions();
        }

        void select() {
            highlightedImage.setVisible(true);
        }

        void unselect() {
            highlightedImage.setVisible(false);
        }

        List<Entity<?>> findPresentEntities() {
            List<Entity<?>> entities = new ArrayList<>();
            entities.addAll(List.of(playerImage, powerUpImage, treasureImage));
            entities.addAll(enemyImages.values());
            entities.removeIf(not(Entity::isPresent));
            return entities;
        }

        void flickerDisplayCheck() {
            var presentEntities = findPresentEntities();
            if (presentEntities.size() < 2) {
                presentEntities.forEach(Entity::removeFlicker);
                return;
            }

            Action[] flickers = ComposedActions.multiFlicker(BASE_SPRITE_TIME, presentEntities.size());
            for (int i = 0; i < presentEntities.size(); i++) {
                var entity = presentEntities.get(i);
                entity.activateFlicker(flickers[i]);
            }
        }

        void spawnPlayer(Player player) {
            Texture texture = playerTextures.get(player.getID() + 1);
            playerImage.init(new Image(texture));
            playerImage.actor.setAlign(Align.center);
        }

        void spawnPowerUp(PowerUp powerUp) {
            powerUpImage.init(new Image(powerTexture));
            powerUpImage.actor.setAlign(Align.center);
        }

        void spawnTreasure(int treasure) {
            treasureImage.init(treasureUIElements.get(treasure));
        }

        void spawnEnemy(Enemy enemy) {
            Texture t = enemyTextures.get(enemy.type());
            Entity<Image> entity = enemyImages.get(enemy.type());
            entity.init(new Image(t));
        }

        void nullifyEnemy(Enemy enemy) {
            enemyImages.get(enemy.type()).nullify();
        }

        void handleEntityTransition(TransitionInfo info) {
            switch(info) {
                // added
                case PlayerTransition(var player, var added)     when added -> spawnPlayer(player);
                case EnemyTransition(var enemy, var added)       when added -> spawnEnemy(enemy);
                case PowerUpTransition(var powerUp, var added)   when added -> spawnPowerUp(powerUp);
                case TreasureTransition(var treasure, var added) when added -> spawnTreasure(treasure);

                // removed
                case PlayerTransition _1  when !tile.hasPlayer() -> playerImage.nullify();
                case EnemyTransition(var enemy, var _1) when !tile.hasEnemyType(enemy.type()) -> nullifyEnemy(enemy);
                case PowerUpTransition _1  -> powerUpImage.nullify();
                case TreasureTransition _1 -> treasureImage.nullify();
                case EnemyTransition _1 -> {}
                case PlayerTransition _1 -> {}
            }
        }

        TileSprite selectSprite() {
            return switch (tile.getPathCount()) {
                case 2 -> {
                    if (tile.hasPath(Direction.UP) && tile.hasPath(Direction.DOWN))
                        yield TileSprite.STRAIGHT_NS;

                    if (tile.hasPath(Direction.RIGHT) && tile.hasPath(Direction.LEFT))
                        yield TileSprite.STRAIGHT_EW;

                    if (tile.hasPath(Direction.UP) && tile.hasPath(Direction.RIGHT))
                        yield TileSprite.CORNER_NE;

                    if (tile.hasPath(Direction.RIGHT) && tile.hasPath(Direction.DOWN))
                        yield TileSprite.CORNER_ES;

                    if (tile.hasPath(Direction.DOWN) && tile.hasPath(Direction.LEFT))
                        yield TileSprite.CORNER_SW;

                    yield TileSprite.CORNER_NW;
                }

                case 3 -> {
                    if (!tile.hasPath(Direction.UP))
                        yield TileSprite.FORK_MISSING_N;

                    if (!tile.hasPath(Direction.RIGHT))
                        yield TileSprite.FORK_MISSING_E;

                    if (!tile.hasPath(Direction.DOWN))
                        yield TileSprite.FORK_MISSING_S;

                    yield TileSprite.FORK_MISSING_W;
                }

                case 4 -> TileSprite.FOUR_WAY;

                default -> TileSprite.EMPTY;
            };
        }

        private class Entity<A extends Widget> {
            A actor;
            Action flicker;

            void init(A newActor) {
                if (!isPresent()) {
                    actor = newActor;
                    tileGraphics.addActor(newActor);
                }
                flickerDisplayCheck();
            }

            void nullify() {
                tileGraphics.removeActor(actor);
                actor = null;
                flickerDisplayCheck();
            }

            // Only callable when present.
            void activateFlicker(Action flickerAction) {
                if (flicker != null) {
                    removeFlicker();
                }
                flicker = flickerAction;
                actor.addAction(flicker);
            }

            void removeFlicker() {
                actor.removeAction(flicker);
                actor.setVisible(true);
                flicker = null;
            }

            boolean isPresent() {
                return actor != null;
            }
        }
    }

    private class ArrowUI implements Showable {
        final ShiftID shiftArrowID;

        final Image arrowImage;
        final OnClickListener listener = new OnClickListener();

        ArrowUI(ShiftID id) {
            shiftArrowID = id;
            arrowImage = new Image(arrowTexture);

            Vector2 worldPos = toWorldPos(getArrowGridPos(shiftArrowID));
            arrowImage.setPosition(worldPos.x, worldPos.y);
            arrowImage.setSize(tileSize, tileSize);
            arrowImage.setOrigin(tileSize/2, tileSize/2);
            arrowImage.setRotation(shiftArrowID.dir().degrees());
            arrowImage.addListener(listener);
        }



        @Override
        public void show() {
            STAGE.addActor(arrowImage);
        }

        Vector2 getArrowGridPos(ShiftID id) {
            Direction dir = id.dir().inverse(); // "LEFT" arrows appear on the right, and so on.
            int index = id.index();

            Vector2 pos = dir.vector();
            Vector2 gridSize = boardState.getGridSize();
            if (pos.x > 0 || pos.y > 0) {
                pos.scl(dir.isVertical() ? gridSize.y : gridSize.x);
            }
            if (dir.isVertical()) {
                pos.add(index, 0);
            }
            else {
                pos.add(0, index);
            }

            return pos;
        }
    }
    private enum TileSprite {
        STRAIGHT_NS("Tiles/StraightNS.png"),
        STRAIGHT_EW("Tiles/StraightEW.png"),

        CORNER_NE("Tiles/CornerNE.png"),
        CORNER_ES("Tiles/CornerES.png"),
        CORNER_SW("Tiles/CornerSW.png"),
        CORNER_NW("Tiles/CornerNW.png"),

        FORK_MISSING_N("Tiles/ForkMissingN.png"),
        FORK_MISSING_E("Tiles/ForkMissingE.png"),
        FORK_MISSING_S("Tiles/ForkMissingS.png"),
        FORK_MISSING_W("Tiles/ForkMissingW.png"),

        FOUR_WAY("Tiles/FourWay.png"),
        EMPTY("Tiles/EmptyTile.png");

        final String path;

        private TileSprite(String path) {
            this.path = path;
        }

        static Map<TileSprite, Texture> load() {
            Map<TileSprite, Texture> textures = new EnumMap<>(TileSprite.class);
            for (var sprite: values()) {
                textures.put(sprite, new Texture(sprite.path));
            }
            return textures;
        }
    }
}
