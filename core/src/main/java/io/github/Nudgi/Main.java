package io.github.Nudgi;

import static io.github.Nudgi.ui.StageManager.STAGE;
import static io.github.Nudgi.ui.StageManager.VIEW;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;

import io.github.Nudgi.control.GameManager;
import io.github.Nudgi.control.NetworkController;
import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.UIManager;
import io.github.Nudgi.ui.UIService;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    private Board board;
    private GameManager game;
    private PlayerManager playerManager;
    private NetworkController controller; 
    private UIManager ui;

    @Override
    public void create() {
        int marginSize = 90;
        Vector2 windowSize = StageManager.getWorldSize();
        float boardSize = Math.min(windowSize.x, windowSize.y) - marginSize*2;
        Vector2 boardPos = new Vector2(windowSize.x/2-boardSize/2,windowSize.y/2-boardSize/2);

        playerManager = new PlayerManager();
        board = new Board(9, 9);
        ui = new UIManager(board, boardSize, boardPos, playerManager);
        game = new GameManager(board, ui, playerManager);
        controller = new NetworkController(game);
        game.setDispatcher(controller::fire);
        Gdx.input.setInputProcessor(STAGE);
    }

    @Override 
    public void resize(int width, int height) {
        VIEW.update(width, height);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);
        game.update();
        STAGE.getViewport().apply();
        STAGE.act();
        STAGE.draw();
    }

    @Override
    public void dispose() {
        game.dispose();
        STAGE.dispose();
        UIService.dispose();
    }
}
