package io.github.Nudgi.entities.board;

import io.github.Nudgi.entities.PowerUp;
import io.github.Nudgi.entities.board.Tile.TransitionInfo.*;
import io.github.Nudgi.entities.enemy.Enemy;
import io.github.Nudgi.entities.enemy.EnemyType;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.util.Direction;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public class Tile {
    private static final int NORTH = 0x1, EAST = 0x2, SOUTH = 0x4, WEST = 0x8;

    private final int tileID;
    private final ArrayList<Player> players = new ArrayList<>();
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private int paths = 0;
    private int rotation = 0;
    private Integer treasure = null;
    private PowerUp powerUp = null;

    private Consumer<TransitionInfo> transitionControl = _1 -> {};
    private Runnable pathsListener = () -> {};
    private Runnable rotationListener = () -> {};

    public Tile(boolean north, boolean south, boolean east, boolean west, int tileID){
        this.tileID = tileID;

        int newPaths = 0;
        newPaths |= north ? NORTH:0;
        newPaths |= east ? EAST:0;
        newPaths |= south ? SOUTH:0;
        newPaths |= west ? WEST:0;

        setPaths(newPaths);
        setRotation();
    }

    public Tile(int tileID){
        this.tileID = tileID;
        generatePaths();
    }

    private void generatePaths(){
        // Choose some path amount, more likely to be 2 or 3
        int[] allowed = {2, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4};
        int pathAmount = allowed[ThreadLocalRandom.current().nextInt(allowed.length)];

        // Flip paths bits to 1 if they are a path
        while(Integer.bitCount(paths) < pathAmount){
            int dir = ThreadLocalRandom.current().nextInt(4);
            paths |= (1<<dir);
        }
        pathsListener.run();
        setRotation();
    }

    public boolean isStraight() {
        return hasPath(NORTH) && hasPath(SOUTH) || hasPath(EAST) && hasPath(WEST);
    }

    public boolean empty() {
        return paths == 0;
    }

    public int getRotation() {
        return rotation;
    }

    private void setRotation(){
        rotation = switch(getPathCount()) {
            case 2 -> (isStraight()) ? getStraightRotation() : getBentRotation();
            case 3 -> {
                if(!hasPath(SOUTH)){
                    yield 0;
                } else if(!hasPath(EAST)){
                    yield 1;
                } else if(!hasPath(NORTH)){
                    yield 2;
                } else{
                    yield 3;
                }
            }
            default -> 0;
        };
        rotationListener.run();
    }

    private int getStraightRotation() {
        return hasPath(NORTH) ? 1 : 0;
    }

    private int getBentRotation() {
        if(hasPath(NORTH) && hasPath(WEST)) return 0;
        if(hasPath(SOUTH) && hasPath(WEST)) return 1;
        if(hasPath(SOUTH) && hasPath(EAST)) return 2;
        return 3;
    }

    private boolean hasPath(int dir){
        return (paths & dir) != 0;
    }

    public boolean hasPath(Direction dir) {
        return hasPath(dir.mask());
    }

    public int getPaths() {
        return paths;
    }

    public int getID() {
        return tileID;
    }

    public int getPathCount() {
        return Integer.bitCount(paths);
    }

    public void setPaths(int newPaths) {
        if (newPaths == paths) return;
        paths = newPaths;
        setRotation();
        pathsListener.run();
    }

    public ArrayList<Player> getPlayersOnTile() {
        return new ArrayList<>(players);
    }

    public boolean containsPlayer(Player p) {
        return players.contains(p);
    }

    public boolean hasPlayer() {
        return players.size() > 0;
    }

    public void addPlayer(Player p) {
        players.add(p);
        transitionControl.accept(new PlayerTransition(p, true));
    }

    public void removePlayer(Player p) {
        if (players.remove(p)) {
            transitionControl.accept(new PlayerTransition(p, false));
        }
    }

    public ArrayList<Enemy> getEnemiesOnTile() {
        return new ArrayList<>(enemies);
    }

    public boolean containsEnemy(Enemy e) {
        return enemies.contains(e);
    }

    public void addEnemy(Enemy e) {
        enemies.add(e);
        transitionControl.accept(new EnemyTransition(e, true));
    }

    public void removeEnemy(Enemy e) {
        if (enemies.remove(e)) {
            transitionControl.accept(new EnemyTransition(e, false));
        }
    }
    
    public void addTreasure(int treasure) {
        this.treasure = treasure;
        transitionControl.accept(new TreasureTransition(treasure, true));
    }

    public void addPowerup() {
        powerUp = PowerUp.SPEED_BOOST;
        transitionControl.accept(new PowerUpTransition(powerUp, true));
    }

    public void removePowerup() {
        PowerUp current = powerUp;
        powerUp = null;
        if (current != null) {
            transitionControl.accept(new PowerUpTransition(powerUp, false));
        }
    }

    public void onEntityTransition(Consumer<TransitionInfo> transitionController) {
        transitionControl = transitionControl.andThen(transitionController);
    }

    /**
     * Sets up a listener that activates whenever this tile's paths
     * are changed.
     * @param listener The listener to run. It receives the new path count.
     */
    public void onPathsChanged(Runnable listener) {
        pathsListener = Objects.requireNonNull(listener);
    }

    /**
     * Sets up a listener that activates whenever this tile's rotation
     * is changed.
     * @param listener The listener to run. It receives the new rotation.
     */
    public void onRotationChanged(Runnable listener) {
        rotationListener = Objects.requireNonNull(listener);
    }

    /**
     * Retrieves the treasure ID on this space, if one is present.
     * @return an Optional containing the treasure id on this tile, if any; otherwise an empty Optional.
     */
    public Optional<Integer> getTreasure() {
        return Optional.ofNullable(treasure);
    }

    public Optional<PowerUp> getPowerup() {
        return Optional.ofNullable(powerUp);
    }

    /**
     * Models information about an entity transition, including
     * whether they were added to or removed from the tile.
     */
    public sealed interface TransitionInfo {
        record PlayerTransition(Player player, boolean added)    implements TransitionInfo {}
        record TreasureTransition(int treasure, boolean added)   implements TransitionInfo {}
        record EnemyTransition(Enemy enemy, boolean added)       implements TransitionInfo {}
        record PowerUpTransition(PowerUp powerUp, boolean added) implements TransitionInfo {}
    }

    public boolean hasEnemy() {
        return enemies.size() > 0;
    }

    public boolean hasEnemyType(EnemyType type) {
        return enemies.stream().anyMatch(e -> e.type() == type);
    }
}
