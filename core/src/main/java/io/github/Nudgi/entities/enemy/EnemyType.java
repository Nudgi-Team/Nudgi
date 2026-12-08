package io.github.Nudgi.entities.enemy;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.board.Tile;

public enum EnemyType {
    BASIC ("Enemy.png"),
    THE_CHASER ("TheChaser.png") {
        // If a player is reachable fromm the current position: Moves one step closer to that player.
        // Otherwise, uses default EnemyType behavior.
        @Override 
        public Vector2 move(Board board, Vector2 currentPosition) {
            Optional<Vector2> step = board.nextStepToward(currentPosition, Tile::hasPlayer);

            // If no player reachable (walls in the way): wander randomly instead
            return step.orElseGet(() -> super.move(board, currentPosition));
        }
    };

    private final String texturePath;

    private EnemyType(String texturePath) {
        this.texturePath = texturePath;
    }

    public String getTexturePath() {
        return texturePath;
    }

    /** 
     * Calculates movement for this enemy, returning a Vector2 representing
     * the enemy's next movement. EnemyType constants may override this method
     * to provide an alternative algorithm.
     * @param board the current board state.
     * @param currentPosition the current position of the Enemy.
     * @return A Vector2 representing the enemy's intended movement. May be equal to its current position.
     * @implSpec The default implementation returns a random tile orthogonally
     * adjacent to {@code currentPosition} not blocked by a wall, if possible.
     * Otherwise, it returns {@code currentPosition}.
     */
    public Vector2 move(Board board, Vector2 currentPosition) {
        List<Vector2> tiles = board.getAdjacentPositions(currentPosition, true);

        return (!tiles.isEmpty()) 
            ? tiles.get(ThreadLocalRandom.current().nextInt(tiles.size()))
            : currentPosition;
    }
}