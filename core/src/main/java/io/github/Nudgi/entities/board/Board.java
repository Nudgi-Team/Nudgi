package io.github.Nudgi.entities.board;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.ShiftID;
import io.github.Nudgi.entities.board.tileinfo.PowerUpTileInfo;
import io.github.Nudgi.entities.board.tileinfo.TileInfo;
import io.github.Nudgi.entities.board.tileinfo.TreasureTileInfo;
import io.github.Nudgi.entities.enemy.Enemy;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.util.Corner;
import io.github.Nudgi.util.Direction;

public final class Board {
    private static final List<Vector2> SPAWN_POSITIONS = new ArrayList<>();
    static {
        for (Corner corner: Corner.values()) {
            SPAWN_POSITIONS.add(corner.apply(3, 5));
        }
    }

    private Iterator<Vector2> it = SPAWN_POSITIONS.iterator();

    private final Tile[][] tiles;
    private final Vector2 gridSize;
    private final Map<Direction, ShiftID[]> arrows = new EnumMap<>(Direction.class);

    private BiConsumer<TileInfo, Boolean> tileMovedListener = (_1, _2) -> {};

    public Board(int sizeX, int sizeY){
        gridSize = new Vector2(sizeX, sizeY);
        tiles = new Tile[(int)gridSize.x][(int)gridSize.y];
        generateBoard();
        generateArrows();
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

    private void generateArrows() {
        // Based on the direction that the arrow is facing.
        for (Direction dir: Direction.values()) {
            int bounds = getArrowBounds(dir);
            ShiftID[] arr = new ShiftID[bounds];

            for (int i = 0; i < bounds; i++) {
                arr[i] = new ShiftID(i+1, dir);
            }
            arrows.put(dir, arr);
        }
    }

    public void onTileMoved(BiConsumer<TileInfo, Boolean> action) {
        tileMovedListener = tileMovedListener.andThen(action);
    }

    public void shift(ShiftID id) {
        shift(id.index(), id.dir());
    }

    private void moveTile(List<TileInfo> movedTiles, Tile usingTileAt, int toX, int toY) {
        tiles[toX][toY] = usingTileAt;
        movedTiles.add(new TileInfo(new Vector2(toX, toY), usingTileAt));
    }

    private void moveTile(List<TileInfo> movedTiles, int fromX, int fromY, int toX, int toY) {
        moveTile(movedTiles, tiles[fromX][fromY], toX, toY);
    }

    private void shift(int index, Direction direction) {
        Tile wrap = switch (direction) {
            case DOWN -> tiles[index][0];
            case UP -> tiles[index][(int) (gridSize.y - 1)];
            case LEFT -> tiles[0][index];
            case RIGHT -> tiles[(int) (gridSize.x - 1)][index];
        };
        List<TileInfo> movedTiles = new ArrayList<>();

        switch (direction) {
            case DOWN -> {
                for (int y = 1; y < gridSize.y; y++) {
                    moveTile(movedTiles, index, y, index, y-1);
                }
                moveTile(movedTiles, wrap, index, (int)gridSize.y - 1);
            }
            case UP -> {
                for (int y = (int) (gridSize.y - 2); y >= 0; y--) {
                    moveTile(movedTiles, index, y, index, y+1);
                }
                moveTile(movedTiles, wrap, index, 0);
            }
            case LEFT -> {
                for (int x = 1; x < gridSize.x; x++) {
                    moveTile(movedTiles, x, index, x-1, index);
                }
                moveTile(movedTiles, wrap, (int)gridSize.x - 1, index);
            }
            case RIGHT -> {
                for (int x = (int) (gridSize.x - 2); x >= 0; x--) {
                    moveTile(movedTiles, x, index, x+1, index);
                }
                moveTile(movedTiles, wrap, 0, index);
            }
        }
        movedTiles.forEach(tile -> tileMovedListener.accept(tile, tile.tile() == wrap));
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

    public int tileCount() {
        return (int)(gridSize.x * gridSize.y);
    }

    public TileInfo getPlayerPosition(Player p) {
        return search(info -> info.tile().containsPlayer(p))
            .orElseThrow(() -> new IllegalArgumentException("For input player " + p.getID()));
    }

    public TileInfo getEnemyPosition(Enemy e) {
        return search(info -> info.tile().containsEnemy(e))
            .orElseThrow(IllegalArgumentException::new);
    }


    /**
     * Moves the player from one tile to another.
     * Do not use this method if the player isn't already on the board (use {@code initializePlayer} instead).
     * @param p the player to be moved
     * @param newLocation where their new location will be
     */
    public void movePlayer(Player p, Vector2 newLocation) {
        Tile startingTile = getPlayerPosition(p).tile();
        Tile endingTile = fetchTile(newLocation);

        if (startingTile == endingTile) { return; }

        startingTile.removePlayer(p);
        endingTile.addPlayer(p);
    }

    public void moveEnemy(Enemy e, Vector2 newLocation) {
        Tile startingTile = getEnemyPosition(e).tile();
        Tile endingTile = fetchTile(newLocation);

        if (startingTile == endingTile) { return; }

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
        start.addPlayer(p);
    }

    private Vector2 nextEnemySpawnPoint() {
        if (!it.hasNext()) {
            it = SPAWN_POSITIONS.iterator();
        }
        return it.next();
    }

    public void initializeEnemy(Enemy e) {
        Vector2 startingLocation = nextEnemySpawnPoint();
        Tile start = fetchTile(startingLocation);
        start.addEnemy(e);
    }
    
    public boolean playerOnPosition(Player player, Vector2 pos) {
        return getPlayerPosition(player).pos().epsilonEquals(pos);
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

    public void placePowerUp(PowerUpTileInfo info) {
        TileInfo target = fetchTile(info.onTileID());
        target.tile().addPowerup();
    }

    public Vector2 getGridSize() {
        return gridSize;
    }

    public Tile fetchTile(Vector2 pos) {
        return tiles[(int)pos.x][(int)pos.y];
    }


    public Vector2 cornerToGrid(Corner corner) {
        return corner.vector()
            .scl(gridSize)
            .sub(corner.vector());
    }

    /**
     * Returns a TileInfo representing the player's starting corner.
     * @param player the player
     * @return A TileInfo describing the player's starting corner.
     */
    public TileInfo playerStartingCorner(Player player) {
        Vector2 pos = cornerToGrid(player.getStartingCorner());
        return new TileInfo(pos, fetchTile(pos));
    }

    public Tile[] getCorners() {
        return Arrays.stream(Corner.values())
            .map(this::cornerToGrid)
            .map(this::fetchTile)
            .toArray(Tile[]::new);
    }

    public boolean isCorner(int tileID) {
        for (Tile t: getCorners()) {
            if (t.getID() == tileID) {
                return true;
            }
        }
        return false;
    }

    public boolean isCorner(Tile t) {
        return isCorner(t.getID());
    }

    public boolean isCorner(Vector2 v) {
        return isCorner(fetchTile(v));
    }

    public boolean isCorner(TileInfo t) {
        return isCorner(t.tile());
    }

    public boolean hasPower(TileInfo t) {
        return t.tile().getPowerup().isPresent();
    }

    /**
     * Returns a list of all tiles on the board with their positions
     * @return A list containing all tiles on the board, alongside their corresponding position.
     */
    public List<TileInfo> getTiles() {
        List<TileInfo> tiles = new ArrayList<>();
        forEachTile(tiles::add);
        return tiles;
    }

    public List<ShiftID> getArrows() {
        List<ShiftID> arrows = new ArrayList<>();
        forEachArrow(arrows::add);
        return arrows;
    }

    private boolean meetsConditions(TileInfo t, List<Predicate<? super TileInfo>> conditions) {
        return conditions.stream().allMatch(c -> c.test(t));
    }

    /**
     * Selects a number of random tiles up to {@code amount}, which fulfill all
     * of the conditions passed. Fewer tiles than the requested {@code amount} may
     * be returned if not enough tiles are present satisfying the required conditions.
     * @param amount the maximum amount of tiles to return
     * @param conditions the conditions, if any, that selected tiles must pass. 
     * Any tile may be present if conditions is empty.
     * @return A list containing up to {@code amount} randomly selected TileInfo records
     * representing that many tiles, and which meet all specified conditions, if any.
     * @throws IndexOutOfBoundsException if {@code amount < 0}
     * @throws NullPointerException if {@code conditions == null} or any element 
     * in {@code conditions} is {@code null}
     * @see #randomTiles(int)
     * @see #randomTile(List)
     * @see #randomTile()
     */ 
    public List<TileInfo> randomTiles(int amount, List<Predicate<? super TileInfo>> conditions) {
        List<TileInfo> available = getTiles();

        available.removeIf(t -> !meetsConditions(t, conditions));
        if (amount < available.size()) {
            Collections.shuffle(available);
        }

        return available.subList(0, Math.min(amount, available.size()));
    }

    /**
     * No-conditions specialization of {@link #randomTiles(int, List)}, selecting a number
     * of random tiles from any possible tile on the board. This method offers a guarantee
     * that {@code amount} tiles will be selected, as long as that many tiles are present
     * on the board.
     * @param amount the number of tiles to select.
     * @return A list of length {@code amount} containing randomly selected TileInfo records
     * representing that many tiles, or less only if {@code amount > tileCount()}.
     * @throws IndexOutOfBoundsException if {@code amount < 0}
     */
    public List<TileInfo> randomTiles(int amount) {
        return randomTiles(amount, List.of());
    }

    /**
     * Single-tile specialization of {@link #randomTiles(int, List)}, selecting
     * only up to a single tile meeting the specified conditions.
     * @param conditions the conditions, if any, that the selected tile must pass.
     * @return An Optional containing a TileInfo
     * describing a random tile meeting the specified conditions, if any;
     * otherwise an empty Optional.
     * @throws NullPointerException if {@code conditions == null} or any 
     * element in {@code conditions} is {@code null}
     */
    public Optional<TileInfo> randomTile(List<Predicate<? super TileInfo>> conditions) {
        return randomTiles(1, conditions).stream().findFirst();
    }

    /**
     * 0-arity specialization of {@link #randomTile(List)}, offering 
     * a guarantee that if this method returns, a valid TileInfo will be returned.
     * @return A TileInfo describing a randomly selected tile.
     * @throws IllegalStateException if the board is invalid.
     */
    public TileInfo randomTile() {
        return randomTile(List.of()).orElseThrow(IllegalStateException::new);
    }


    public TileInfo fetchTile(int id) {
        Optional<TileInfo> container = search((info) -> info.tile().getID() == id);
        return container.orElseThrow(IllegalArgumentException::new);
    }

    public Vector2 fetchTilePos(Tile tile) {
        return search(info -> info.tile() == tile)
            .orElseThrow(IllegalArgumentException::new)
            .pos();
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

    public void forEachTile(Consumer<TileInfo> func) {
        for (int x = 0; x < gridSize.x; x++) {
            for (int y = 0; y < gridSize.y; y++) {
                func.accept(new TileInfo(new Vector2(x, y), tiles[x][y]));
            }
        }
    }

    public List<TileInfo> searchAll(Predicate<TileInfo> predicate) {
        List<TileInfo> results = new ArrayList<>();
        forEachTile(info -> {
            if (predicate.test(info)) {
                results.add(info);
            }
        });
        return results;
    }

    public void forEachArrow(Consumer<ShiftID> func) {
        arrows.forEach((dir, arrowList) -> {
            for (ShiftID arrow: arrowList) {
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

    public boolean enemyWithinOneTile(Vector2 pos){
        Tile currentTile = fetchTile(pos);
        if(currentTile.hasEnemy()) return true;

        for(Vector2 position : getAdjacentPositions(pos, true)){
            if(fetchTile(position).hasEnemy()) return true;
        }

        return false;
    }
}
