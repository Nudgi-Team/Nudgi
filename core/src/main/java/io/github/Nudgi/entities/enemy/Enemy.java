package io.github.Nudgi.entities.enemy;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.board.Board;

public record Enemy (EnemyType type, int id) {
    /**
     * Calculates the next movement for this enemy, based on the current board state
     * and this enemy's type.
     * @param board the current board state
     * @return the next movement for this Enemy.
     */
    public Vector2 move(Board board) {
        return type.move(board, board.getEnemyPosition(this).pos());
    }
}
