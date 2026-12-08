package io.github.Nudgi.entities.enemy;

import java.util.Objects;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.board.Board;

/**
 * An instance of Enemy represents a distinct enemy on the board.
 * @param type The type of this enemy.
 * @param id the ID of this enemy.
 */
public record Enemy (EnemyType type, int id) {
    /**
     * Creates a new Enemy on the board.
     * @param type the type of enemy.
     * @param id the ID of the enemy.
     * @throws NullPointerException if {@code type == null}
     */
    public Enemy {
        Objects.requireNonNull(type);
    }

    /**
     * Calculates the next movement for this enemy, based on the current board state
     * and this enemy's type.
     * @param board the current board state
     * @return the next movement for this Enemy.
     * @throws NullPointerException if {@code board == null}
     */
    public Vector2 move(Board board) {
        return type.move(board, board.getEnemyPosition(this).pos());
    }
}
