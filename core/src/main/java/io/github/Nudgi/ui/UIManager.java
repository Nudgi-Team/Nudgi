package io.github.Nudgi.ui;

import java.util.List;

import com.badlogic.gdx.math.Vector2;

import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.board.Tile;
import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.ui.StageManager.Mode;
import io.github.Nudgi.ui.game.BoardUI;
import io.github.Nudgi.ui.game.PowerUpUI;
import io.github.Nudgi.ui.game.TreasureUI;
import io.github.Nudgi.ui.lobby.LobbyUI;


public class UIManager {
    private final PlayerManager playerManager;
    private final Board board;
    private final float boardSize;
    private final Vector2 boardPos;

    private LobbyUI lobby;
    private TreasureUI treasureUi; 
    private BoardUI boardUi;
    private PowerUpUI powerUpUI;

    public UIManager(Board board, float boardSize, Vector2 boardPos, PlayerManager playerManager) {
        this.board = board;
        this.boardSize = boardSize;
        this.boardPos = boardPos;
        this.playerManager = playerManager;
        StageManager.onModeChanged(this::setMode);
    }

    public GameUI getGameUI() {
        if (StageManager.getStageMode() != Mode.GAME) {
            throw new IllegalStateException("Not in game");
        }
        return new GameUI(treasureUi, boardUi, powerUpUI);
    }

    public LobbyUI getLobbyUI() {
        if (StageManager.getStageMode() != Mode.LOBBY) {
            throw new IllegalStateException("Not in lobby");
        }
        return lobby;
    }

    public void selectTiles(List<Tile> tiles) {
        boardUi.selectTiles(tiles);
    }

    public void unselectAllTiles() {
        boardUi.clearSelectedTiles();
    }

    public void update() {
        if (boardUi != null) {
            boardUi.update();
        }
    }

    private void setMode(Mode mode) {
        switch(mode) {
            case LOBBY -> setToLobby();
            case GAME -> setToGame();
        }   
    }

    private void setToLobby() {
        lobby = new LobbyUI(playerManager);
        lobby.show();
    }

    private void setToGame() {
        if (lobby != null) {
            lobby.dispose();
        }
        lobby = null;
        treasureUi = new TreasureUI(playerManager);
        powerUpUI = new PowerUpUI(playerManager);
        boardUi = new BoardUI(board, boardSize, boardPos);
        
        treasureUi.show();
        boardUi.show();
        powerUpUI.show();
    }

    public record GameUI(TreasureUI treasure, BoardUI board, PowerUpUI powerUpUI) {}
}
