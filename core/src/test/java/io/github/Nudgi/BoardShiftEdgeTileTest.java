package io.github.Nudgi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.ShiftID;
import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.board.Tile;
import io.github.Nudgi.entities.board.tileinfo.TileInfo;
import io.github.Nudgi.util.Direction;

class BoardShiftEdgeTileTest {
    @Test
    void identifiesTheWrappedTileForEveryShiftDirection() {
        for (Direction direction : Direction.values()) {
            Board board = new Board(5, 5);
            int index = 2;
            Vector2 start = switch (direction) {
                case UP -> new Vector2(index, 4);
                case RIGHT -> new Vector2(4, index);
                case DOWN -> new Vector2(index, 0);
                case LEFT -> new Vector2(0, index);
            };
            Tile wrappedTile = board.fetchTile(start);
            List<TileInfo> edgeTiles = new ArrayList<>();

            board.onTileMoved((info, isEdgeTile) -> {
                if (isEdgeTile) {
                    edgeTiles.add(info);
                }
            });
            board.shift(new ShiftID(index, direction));

            assertEquals(1, edgeTiles.size(), direction.toString());
            assertSame(wrappedTile, edgeTiles.get(0).tile(), direction.toString());
        }
    }
}
