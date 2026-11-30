package io.github.Nudgi;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

import io.github.Nudgi.entities.Enemy;
import io.github.Nudgi.entities.Player;
import io.github.Nudgi.entities.ShiftArrow;
import io.github.Nudgi.entities.Tile;
import io.github.Nudgi.entities.ShiftID;

public class Board {
    private final Tile[][] tiles;
    private final Vector2 position;
    private final Vector2 gridSize;
    private final float tileSize;
    private final Map<Direction, ShiftArrow[]> arrows = new EnumMap<>(Direction.class);

    public Board(Vector2 _position, float _size, Vector2 _gridSize){
        gridSize = _gridSize;
        // Keep all tiles square while still fitting on the screen
        tileSize = _size / Math.max(gridSize.x, gridSize.y);
        tiles = new Tile[(int) gridSize.x][(int) gridSize.y];

        // Keep board in the center of the screen
        float boardWidth  = tileSize * gridSize.x;
        float boardHeight = tileSize * gridSize.y;
        position = new Vector2(
            _position.x + (_size - boardWidth)  / 2f,
            _position.y + (_size - boardHeight) / 2f
        );
        generateBoard();
        generateArrows();
        forEachTile((pos, target) -> {
            Vector2 worldPos = toWorldPos(pos);
            target.setGraphics(worldPos.x, worldPos.y, tileSize, tileSize);
        });
    }

    private void generateBoard(){
        int id = 0;
        for(int x = 0; x < gridSize.x; x++){
            for(int y = 0; y < gridSize.y; y++){
                id++;
                // If tile is at the corner, set the tiles shape
                if((x == 0 || x == gridSize.x-1) && (y == 0 || y == gridSize.y-1)){
                    tiles[x][y] = new Tile(y == 0, y != 0, x == 0, x != 0, id);
                    continue;
                }
                tiles[x][y] = new Tile(id);
            }
        }
    }

    private int getArrowBounds(Direction dir) {
        return (int)(dir.isVertical() ? gridSize.x - 2 : gridSize.y - 2);
    }

    private Vector2 getArrowGridPos(ShiftArrow arrow) {
        ShiftID id = arrow.getID();
        Direction dir = id.dir().inverse(); // "LEFT" arrows appear on the right, and so on.
        int index = id.index();

        Vector2 pos = dir.vector();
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

    private void generateArrows() {
        // Based on the direction that the arrow is facing.
        for (Direction dir: Direction.values()) {
            int bounds = getArrowBounds(dir);
            ShiftArrow[] arr = new ShiftArrow[bounds];

            for (int i = 0; i < bounds; i++) {
                arr[i] = new ShiftArrow(new ShiftID(i+1, dir));
                
                Vector2 worldPos = toWorldPos(getArrowGridPos(arr[i]));
                Image arrowImage = arr[i].getActor();
                arr[i].setPosition(worldPos);
                arr[i].setSizeSquare(tileSize);
                arrowImage.setOrigin(tileSize/2, tileSize/2);
                arrowImage.setRotation(dir.degrees());
            }
            arrows.put(dir, arr);
        }
    }



    public void shift(ShiftID id) {
        shift(id.index(), id.dir());
    }

    private void moveTile(Tile usingTileAt, int toX, int toY) {
        tiles[toX][toY] = usingTileAt;
        tiles[toX][toY].setPosition(toWorldPos(toX, toY));
    }

    private void moveTile(int fromX, int fromY, int toX, int toY) {
        moveTile(tiles[fromX][fromY], toX, toY);
    }

    public void shift(int index, Direction direction) {
        Tile wrap;

        switch (direction) {
            case DOWN:
                wrap = tiles[index][0];
                for (int y = 1; y < gridSize.y; y++) {
                    moveTile(index, y, index, y-1);
                }
                moveTile(wrap, index, (int)gridSize.y - 1);
                break;

            case UP:
                wrap = tiles[index][(int) (gridSize.y - 1)];
                for (int y = (int) (gridSize.y - 2); y >= 0; y--) {
                    moveTile(index, y, index, y+1);
                }
                moveTile(wrap, index, 0);
                break;

            case LEFT:
                wrap = tiles[0][index];
                for (int x = 1; x < gridSize.x; x++) {
                    moveTile(x, index, x-1, index);
                }
                moveTile(wrap, (int)gridSize.x - 1, index);
                break;

            case RIGHT:
                wrap = tiles[(int) (gridSize.x - 1)][index];
                for (int x = (int) (gridSize.x - 2); x >= 0; x--) {
                    moveTile(x, index, x+1, index);
                }
                moveTile(wrap, 0, index);
                break;
        }
    }

    // Only call for adjacent tiles.
    private boolean blockedByWall(Vector2 pos1, Vector2 pos2, Direction from1to2) {
        Tile tile1 = fetchTile(pos1);
        Tile tile2 = fetchTile(pos2);

        return (!tile1.hasPath(from1to2) || !tile2.hasPath(from1to2.inverse()));
    }

    /**
     * Returns all positions on the board adjacent to the selected position.
     * @param fromPosition the starting position.
     * @param onlyNonBlocked if true, only returns positions not blocked by a wall.
     * @return the array of adjacent tiles.
     */
    public List<Vector2> getAdjacentPositions(Vector2 fromPosition, boolean onlyNonBlocked) {
        ArrayList<Vector2> adjacent = new ArrayList<>();
        for (Direction dir: Direction.values()) {
            Vector2 newPosition = dir.vector().add(fromPosition);
            if (inRange(newPosition) && !(onlyNonBlocked && blockedByWall(fromPosition, newPosition, dir))) {
                adjacent.add(newPosition);
            }
        }
        return adjacent;
    }


    /**
     * Checks if the provided vector is within the board's bounds.
     * @param v
     * @return true if {@code v} is within the board's bounds.
     */
    public boolean inRange(Vector2 v) {
        return v.x < gridSize.x && v.x >= 0 && v.y < gridSize.y && v.y >= 0;
    }

    /**
     * Converts a position on the board grid to a world position for rendering.
     * @param gridPos
     * @return the world position equivalent of the argument.
     */
    public Vector2 toWorldPos(Vector2 gridPos) {
        return gridPos.cpy().scl(tileSize).add(position);
    }

    public Vector2 toWorldPos(float x, float y) {
        return toWorldPos(new Vector2(x, y));
    }

    public Vector2 getPlayerPosition(Player p) {
        return search(info -> info.tile().containsPlayer(p))
            .orElseThrow(() -> new IllegalArgumentException("For input player " + p.getID())).pos();
    }

    public Vector2 getEnemyPosition(Enemy e) {
        return search(info -> info.tile().containsEnemy(e))
            .orElseThrow(IllegalArgumentException::new).pos();
    }


    /**
     * Moves the player from one tile to another.
     * Do not use this method if the player isn't already on the board (use {@code initializePlayer} instead).
     * This method will also move the Player's Image.
     * @param p the player to be moved
     * @param newLocation where their new location will be
     * @see Board#initializePlayer(Player, Vector2)
     */
    public void movePlayer(Player p, Vector2 newLocation) {
        Tile startingTile = fetchTile(getPlayerPosition(p));
        Tile endingTile = fetchTile(newLocation);

        p.setPosition(toWorldPos(newLocation));

        startingTile.removePlayer(p);
        endingTile.addPlayer(p);
    }

    public void moveEnemy(Enemy e, Vector2 newLocation) {
        Tile startingTile = fetchTile(getEnemyPosition(e));
        Tile endingTile = fetchTile(newLocation);


        e.setPosition(toWorldPos(newLocation));


        startingTile.removeEnemy(e);
        endingTile.addEnemy(e);
    }


    /**
     * Must be called exactly once for each player upon starting the game.
     * This places the Player on a location dependent on their starting Corner.
     * @param p the player to place onto the board, onto their starting Corner..
     */
    public void initializePlayer(Player p) {
        Vector2 startingLocation = cornerToGrid(p.getStartingCorner());
        Tile start = fetchTile(startingLocation);
        p.setPosition(toWorldPos(startingLocation));
        start.addPlayer(p);
    }

    public void initializeEnemy(Enemy e, Vector2 startingLocation) {
        Tile start = fetchTile(startingLocation);
        start.addEnemy(e);
    public boolean playerOnPosition(Player player, Vector2 pos) {
        return getPlayerPosition(player).epsilonEquals(pos);
    }

    public int[] getAllPaths() {
        int[] result = new int[(int) (gridSize.x * gridSize.y)];
        int i = 0;
        for (int x = 0; x < gridSize.x; x++) {
            for (int y = 0; y < gridSize.y; y++) {
                result[i++] = tiles[x][y].getPaths();
            }
        }
        return result;
    }

    public void applyAllPaths(int[] paths) {
        if (paths.length != (int) (gridSize.x * gridSize.y)) {
            throw new IllegalArgumentException("Board size mismatch");
        }
        int i = 0;
        for (int x = 0; x < gridSize.x; x++) {
            for (int y = 0; y < gridSize.y; y++) {
                tiles[x][y].setPaths(paths[i++]);
            }
        }
    }

    public void placeTreasures(TreasureTileInfo[] treasures) {
        for (TreasureTileInfo info: treasures) {
            TileInfo target = fetchTile(info.targetTileID());
            int treasure = info.treasureKind();
            target.tile().addTreasure(treasure);
        }
    }

    public Vector2 getPosition() {
        return new Vector2(position);
    }

    public float getTileSize() {
        return tileSize;
    }

    public Vector2 getGridSize() {
        return new Vector2(gridSize);
    }


    public Tile fetchTile(Vector2 pos) {
        return tiles[(int)pos.x][(int)pos.y];
    }


    public Vector2 cornerToGrid(Corner corner) {
        return corner.vector()
            .scl(gridSize)
            .sub(corner.vector());
    }

    public Tile[] getCorners() {
        return Arrays.stream(Corner.values())
            .map(this::cornerToGrid)
            .map(this::fetchTile)
            .toArray(Tile[]::new);
    }

    private List<Tile> flattened() {
        List<Tile> tiles = new ArrayList<>();
        forEachTile((_, tile) -> tiles.add(tile));
        return tiles;
    }

    public Tile[] randomTilesWithPaths(int amount, boolean excludeStartingTiles) {
        List<Tile> available = flattened();
        Set<Tile> forbiddenTiles = (excludeStartingTiles) ? new HashSet<>(Arrays.asList(getCorners())) : new HashSet<>();

        List<TileInfo> zeroInfos = searchAll(info -> info.tile().getPathCount() == 0);
        final List<Tile> zeroPaths = zeroInfos.stream().map(TileInfo::tile).toList();

        forbiddenTiles.addAll(zeroPaths);
        available.removeAll(forbiddenTiles);
        if (amount > available.size()) { throw new IllegalArgumentException("Request too large: " + amount); }

        int generated = 0;
        Tile[] results = new Tile[amount];
        while (generated < amount) {
            int index = ThreadLocalRandom.current().nextInt(0, available.size());
            Tile target = available.get(index);
            
            if (!forbiddenTiles.contains(target)) { 
                results[generated++] = target;
                available.remove(target);
            }
        }

        return results;
    }


    public TileInfo fetchTile(int id) {
        Optional<TileInfo> container = search((info) -> info.tile().getID() == id);
        return container.orElseThrow(IllegalArgumentException::new);
    }

    public Optional<TileInfo> search(Predicate<TileInfo> predicate) {
        for (int x = 0; x < gridSize.x; x++) {
            for (int y = 0; y < gridSize.y; y++) {
                TileInfo info = new TileInfo(new Vector2(x, y), tiles[x][y]);
                if (predicate.test(info)) {
                    return Optional.of(info);
                }
            }
        }
        return Optional.empty();
    }

    public void forEachTile(BiConsumer<Vector2, Tile> func) {
        for (int x = 0; x < gridSize.x; x++) {
            for (int y = 0; y < gridSize.y; y++) {
                func.accept(new Vector2(x, y), tiles[x][y]);
            }
        }
    }

    public List<TileInfo> searchAll(Predicate<TileInfo> predicate) {
        List<TileInfo> results = new ArrayList<>();
        forEachTile((pos, tile) -> {
            TileInfo info = new TileInfo(pos, tile);
            if (predicate.test(info)) {
                results.add(info);
            }
        });
        return results;
    }

    public void forEachArrow(Consumer<ShiftArrow> func) {
        arrows.forEach((dir, arrowList) -> {
            for (ShiftArrow arrow: arrowList) {
                func.accept(arrow);
            }
        });
    }

    public Set<Vector2> pathFind(Vector2 startingSquare, int distance) {
        Set<Vector2> visited = new HashSet<>();
        Stack<Vector2> explore = new Stack<>();
        explore.add(startingSquare);
        for (int i = 0; i <= distance; i++) {
            // Start the queue and thus first iteration with the player's own tile.
            // On each subsequent iteration, the queue will begin with all adjacent tiles found
            // in the previous iteration, excluding tiles visited in prior iterations.
            // All tiles visited will be marked, including the starting square.
            // Each iteration uses up one movement, with the first iteration only marking the starting square.
            Stack<Vector2> found = new Stack<>();
            while (!explore.empty()) {
                Vector2 pos = explore.pop();
                visited.add(pos);
                List<Vector2> adjacent = getAdjacentPositions(pos, true);
                for (Vector2 item : adjacent) {
                    if (!visited.contains(item)) {
                        found.add(item);
                    }
                }
            }
            explore.addAll(found);
        }
        return visited;
    }

    /**
     * BFS from {@code from} through non-blocked tiles to the nearest tile matching {@code isTarget}.
     * @return the first step of the shortest path, or empty if already on a target or none is reachable.
     */
    public Optional<Vector2> nextStepToward(Vector2 from, Predicate<Tile> isTarget) {
        if (isTarget.test(fetchTile(from))) return Optional.empty();


        Map<Vector2, Vector2> cameFrom = new HashMap<>();
        Deque<Vector2> queue = new ArrayDeque<>();
        cameFrom.put(from, null);
        queue.add(from);


        while (!queue.isEmpty()) {
            Vector2 cur = queue.poll();
            for (Vector2 next : getAdjacentPositions(cur, true)) {
                if (cameFrom.containsKey(next)) continue;
                cameFrom.put(next, cur);
                if (isTarget.test(fetchTile(next))) {
                    // Walk back to the tile adjacent to the start
                    Vector2 step = next;
                    while (!cameFrom.get(step).equals(from)) step = cameFrom.get(step);
                    return Optional.of(step);
                }
                queue.add(next);
            }
        }
        return Optional.empty();
    }

    /*
    public Vector2 toGrid(Vector2 worldPos) {
        float gx = (worldPos.x - position.x) / tileSize;
        float gy = (worldPos.y - position.y) / tileSize;


        int x = (int)Math.floor(gx);
        int y = (int)Math.floor(gy);


        return new Vector2(x, y);
    }

    public Vector2 toGrid(Vector2 worldPos) {
        float gx = (worldPos.x - position.x) / tileSize;
        float gy = (worldPos.y - position.y) / tileSize;

        int x = (int)Math.floor(gx);
        int y = (int)Math.floor(gy);

        return new Vector2(x, y);
    }*/

    public boolean enemyWithinOneTile(Vector2 pos){
        Tile currentTile = fetchTile(pos);
        if(currentTile.hasEnemy()) return true;


        for(Vector2 position : getAdjacentPositions(pos, true)){
            if(fetchTile(pos).hasEnemy()) return true;
        }


        return false;
    }

    public Vector2 getRandomValidPos() {
        int xPos = 0;
        int yPos = 0;
        do{
            xPos = ThreadLocalRandom.current().nextInt((int)gridSize.x);
            yPos = ThreadLocalRandom.current().nextInt((int)gridSize.y);
        }while(fetchTile(new Vector2(xPos,yPos)).getPaths() == 0);
        return new Vector2(xPos, yPos);
    }

}
