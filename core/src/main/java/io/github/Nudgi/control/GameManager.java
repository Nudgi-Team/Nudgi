package io.github.Nudgi.control;

import static io.github.Nudgi.ui.StageManager.STAGE;
import static io.github.Nudgi.ui.StageManager.VIEW;

import static java.util.function.Predicate.not;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.HashSet;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Disposable;

import io.github.Nudgi.control.network.GameClient;
import io.github.Nudgi.control.network.GameServer;
import io.github.Nudgi.control.network.TurnStep;
import io.github.Nudgi.control.network.protocol.*;
import io.github.Nudgi.control.network.protocol.Message.MessageDeserializationException;
import io.github.Nudgi.control.network.protocol.PowerUpMessage.PowerUpAction;
import io.github.Nudgi.control.network.protocol.TreasureMessage.Delta;
import io.github.Nudgi.entities.player.LeaderboardEntry;
import io.github.Nudgi.entities.PowerUp;
import io.github.Nudgi.entities.ShiftID;
import io.github.Nudgi.entities.TreasureManager;
import io.github.Nudgi.entities.board.Board;
import io.github.Nudgi.entities.board.Tile;
import io.github.Nudgi.entities.board.tileinfo.PowerUpTileInfo;
import io.github.Nudgi.entities.board.tileinfo.TileInfo;
import io.github.Nudgi.entities.board.tileinfo.TreasureTileInfo;
import io.github.Nudgi.entities.enemy.Enemy;
import io.github.Nudgi.entities.enemy.EnemyManager;
import io.github.Nudgi.entities.enemy.EnemyType;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.UIManager;
import io.github.Nudgi.ui.UIService;
import io.github.Nudgi.ui.StageManager.Mode;
import io.github.Nudgi.ui.UIManager.GameUI;
import io.github.Nudgi.ui.game.BoardUI;
import io.github.Nudgi.ui.game.FullScreenPopUpUI;
import io.github.Nudgi.ui.game.PowerUpUI;
import io.github.Nudgi.ui.listeners.OnInputListener;
import io.github.Nudgi.ui.listeners.InputResponder.*;
import io.github.Nudgi.ui.lobby.LeaderboardUI;
import io.github.Nudgi.ui.lobby.LobbyUI;


public class GameManager implements Disposable, MessageHandler {
    private static final Consumer<Runnable> mainThread = Gdx.app::postRunnable;   // runs something on the render thread
    
    private final StringBuilder ipBuffer = new StringBuilder();
    private final Label turnPlayerLabel = UIService.createLabel(null);
    private final Label turnStepLabel = UIService.createLabel(null);
    private final List<Tile> eligibleMovement = new ArrayList<>();
    private final Board board;
    private final PlayerManager playerManager;
    private final EnemyManager enemyManager = new EnemyManager();
    private final UIManager ui;
    private final LeaderboardUI leaderboardUI = new LeaderboardUI();
    private final TreasureController treasureController = new TreasureController();
    private final Set<Integer> respawning = new HashSet<>();   // player IDs with a respawn message in flight (render thread only)

    private volatile boolean enemiesPending;   // set by the server at round end, consumed after the last player's move is applied
    private volatile GameServer server;
    private volatile GameClient client;
    private volatile boolean started;              // host or join was chosen
    private volatile boolean rejected;             // server said FULL
    private volatile String status = "Press H to host, J to join";
    private volatile String hostInfo = "";

    private TurnStep step;
    private String shownStatus;
    private int myId = -1;
    private int turnId = -1;
    private boolean typing;
    private boolean devMode = false;
    private Consumer<Message> dispatcher;
    private int movement = 0;


    public GameManager(Board board, UIManager ui, PlayerManager playerManager) {
        this.board = board;
        this.ui = ui;
        this.playerManager = playerManager;

        StageManager.setStageMode(Mode.LOBBY);
        LobbyUI lobby = ui.getLobbyUI();
        lobby.onDevModeClick(this::beginDevMode);
        lobby.onStartClick(() -> client.send(new StartNotification()));

        OnInputListener listener = new OnInputListener();
        listener.setResponder(KeyTyped.class, event -> handleTypedChar(event.character()));
        listener.setResponder(KeyDown.class, event -> handleKeyDown(event.keycode()));
        STAGE.addListener(listener);
    }

    public void update() {
        if (!started && !typing) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.H)) host();
            else if (Gdx.input.isKeyJustPressed(Input.Keys.J)) startTyping();
        }
        String s = status;
        if (networked() && turnId >= 0) {
            s += myTurn() ? "  |  YOUR TURN" : "  |  " + playerManager.fetchPlayer(turnId) + "'s turn";
            turnPlayerLabel.setText(s);
        }
        if (!s.equals(shownStatus)) {
            shownStatus = s;
            Gdx.graphics.setTitle("Nudgi - " + s);
        }
    }

    @Override
    public void dispose() {
        leaderboardUI.dispose();
        GameClient c = client;
        if (c != null) c.close();
        GameServer s = server;
        if (s != null) s.stop();
    }

    private TreasureTileInfo[] generateTreasures() {
        TreasureTileInfo[] results = new TreasureTileInfo[TreasureManager.TREASURE_COUNT];
        List<TileInfo> tiles = board.randomTiles(results.length, List.of(not(board::isCorner)));
        for (int i = 0; i < results.length; i++) {
            results[i] = new TreasureTileInfo(i, tiles.get(i).tile().getID());
        }
        return results;
    }

    private void beginDevMode() {
        devMode = true;
        host();
        status = "Developer Mode";
    }

    private void startGame() {
        StageManager.setStageMode(Mode.GAME);

        GameUI mainUi = ui.getGameUI();
        BoardUI boardUI = mainUi.board();
        PowerUpUI powerUI = mainUi.powerUpUI();
        boardUI.onTileClicked(this::handleTileClick);
        boardUI.onArrowClicked(this::handleArrowClick);
        powerUI.onPowerUpClicked(this::handlePowerClick);

        playerManager.forEach(board::initializePlayer);
        uiInit();

        for (int i = 0; i < 4; i++) {
            EnemyType type = (i < 2) ? EnemyType.BASIC : EnemyType.THE_CHASER;
            Enemy enemy = enemyManager.create(type);
            board.initializeEnemy(enemy);
        }
    }

    private void startTyping() {
        typing = true;
        ipBuffer.setLength(0);
        showTyping();
    }


    private void uiInit() {
        STAGE.addActor(turnPlayerLabel);
        STAGE.addActor(turnStepLabel);

        turnPlayerLabel.setPosition(0.05f*VIEW.getWorldWidth(), VIEW.getWorldHeight()*0.95f);
        turnStepLabel.setY(VIEW.getWorldHeight()*0.05f);
        UIService.centerWidget(turnStepLabel, true, false);
    }

    private void showTyping() {
        status = "Join IP: " + ipBuffer + "_   (Enter = connect, Esc = cancel)";
    }

    private void appendFiltered(CharSequence s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '.' || c == '-') ipBuffer.append(c);
        }
    }

    private boolean handleTypedChar(char c) {
        if (!typing) return false;
        if (c == '\r' || c == '\n') {
            typing = false;
            String ip = ipBuffer.toString().trim();
            join(ip.isEmpty() ? "localhost" : ip);
        } else if (c == '\b') {
            if (!ipBuffer.isEmpty()) ipBuffer.setLength(ipBuffer.length() - 1);
            showTyping();
        } else {
            appendFiltered(String.valueOf(c));
            showTyping();
        }
        return true;
    }

    private boolean handleKeyDown(int keycode) {
        if (!typing) return false;
        if (keycode == Input.Keys.ESCAPE) {
            typing = false;
            status = "Press H to host, J to join";
            return true;
        }
        boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        // Code for handling copy and paste since it's not a true text bar
        if (keycode == Input.Keys.V && ctrl) {
            String clip = Gdx.app.getClipboard().getContents();
            if (clip != null) appendFiltered(clip.trim());
            showTyping();
            return true;
        }
        return false;
    }

    private void connectTo(String host) {
        status = "Connecting to " + host + "...";
        GameClient c = new GameClient(
            line -> mainThread.accept(() -> handleMessage(line)),
            () -> mainThread.accept(this::onDisconnected));
        new Thread(() -> {
            try {
                c.connect(host, GameServer.DEFAULT_PORT);
                client = c;
                if (devMode) {
                    client.send(new StartNotification());
                }
            } catch (IOException e) {
                status = "Could not connect: " + e.getMessage();
                started = false;
            }
        }, "GameClient-connect").start();
    }

    // Standard TCP LAN Connection
    public void host() {
        if (started) return;
        started = true;
        try {
            Vector2 size = board.getGridSize();
            server = new GameServer(
                    GameServer.DEFAULT_PORT,
                    PlayerManager.MAX_PLAYERS,
                    new BoardMessage(board.getAllPaths(), generateTreasures()),
                    () -> enemiesPending = true,
                    (int) (size.x * size.y));
            server.start();
            hostInfo = " - hosting on " + GameServer.getLanAddresses();
            System.out.println("Hosting. Others join with one of: " + GameServer.getLanAddresses());
            connectTo("127.0.0.1"); // Lets the game start hosted "offline" so the game doesn't just freeze
        } catch (IOException e) {
            status = "Host failed: " + e.getMessage();
            server = null;
            started = false;
        }
    }


    public void join(String hostAddress) {
        if (started) return;
        started = true;
        connectTo(hostAddress);
    }


    private void onDisconnected() {
        client = null;
        myId = -1;
        turnId = -1;
        if (!rejected) {
            status = "Disconnected from host";
            endGame("You have been disconnected from the server.");
        }
    }

    private boolean networked() {
        return client != null && myId >= 0;
    }

    private boolean myTurn() {
        return networked() && turnId == myId;
    }

    @Override
    public void onWelcome(int from, WelcomeMessage m) {
        myId = m.getNewID();
        status = "You are player " + getPlayerDisplayID(myId) + hostInfo;
        if (server != null) {
            LobbyUI lobby = ui.getLobbyUI();
            lobby.waitingMode();
        }
    }

    @Override
    public void onBoard(int from, BoardMessage m) {
        int[] paths = m.getPaths();
        TreasureTileInfo[] treasures = m.getTreasureInfo();
        board.applyAllPaths(paths);
        board.placeTreasures(treasures);
    }

    @Override
    public void onPlayerMoved(int from, PlayerMovedMessage m) {
        System.out.println("SERVER RECEIVED PLAYER MOVE");
        Player player = playerManager.fetchPlayer(m.getPlayerID());
        TileInfo target = board.fetchTile(m.getTileID());
        board.movePlayer(player, target.pos());
        clearHighlights();
        generateRandomMovement();
        if (playerWon(player) && myId == player.getID()) {
            client.send(new WinMessage(player.getID()));
        }

        checkForDeath();

        if (server != null && enemiesPending) {
            enemiesPending = false;
            moveEnemies();
        }
    }

    private void spawnRandomPowers(int amount) {
        List<TileInfo> tiles = board.randomTiles(amount, List.of(not(board::isCorner), not(board::hasPower)));
        for (var tileInfo: tiles) {
            var tile = tileInfo.tile();
            PowerUp powerUp = PowerUp.SPEED_BOOST;
            var powerInfo = new PowerUpTileInfo(powerUp, tile.getID());
            client.send(new PowerUpPlacedMessage(powerInfo));
        }
    }
 
    @Override
    public void onEnemyMoved(int from, EnemyMovedMessage m){
        Enemy enemy = findEnemyByID(m.getEnemyID());
        TileInfo target = board.fetchTile(m.getTileID());
        board.moveEnemy(enemy, target.pos());

        checkForDeath();
    }

    @Override
    public void onPlayerRespawned(int from, PlayerRespawnedMessage m)
    {
        Player player = playerManager.fetchPlayer(m.getPlayerID());
        TileInfo target = board.fetchTile(m.getTileID());
        board.movePlayer(player, target.pos());
        respawning.remove(m.getPlayerID());
    }

    @Override
    public void onTurn(int from, TurnMessage m) {
        turnId = m.getTurnPlayerID();
        
        if (playerManager.getYourself().isHost() && ThreadLocalRandom.current().nextDouble(0, 1) < 0.25) {
            spawnRandomPowers(1);
        }
        clearHighlights();
    }

    @Override
    public void onFull(int from) {
        rejected = true;
        started = false;
        status = "Game room is full";
    }

    @Override
    public void onWin(int from, WinMessage m) {
        Player player = playerManager.fetchPlayer(m.getWinnerID());
        endGame(player + " has won!");
    }

    @Override
    public void onShift(int from, ShiftMessage m) {
        ShiftID id = m.getShiftID();
        board.shift(id);
    }

    @Override
    public void onStep(int from, StepMessage m) {
        updateStep(m.getStep());
        if (myTurn()) {
            handleTurnStep(step);
        }
    }

    @Override
    public void onStart(int from) {
        startGame();
        if (playerManager.getYourself().isHost()) {
            spawnRandomPowers(3);
        }
    }

    @Override
    public void onNewPlayer(int from, NewPlayerMessage m) {
        int newPlayerID = m.getNewPlayerID();
        playerManager.create(newPlayerID == 0, newPlayerID == myId, newPlayerID);
    }

    @Override
    public void onTreasure(int from, TreasureMessage m) {
        Player target = playerManager.fetchPlayer(m.getCollectorID());
        treasureController.handleTreasureEvent(target, m.getTreasureCountDelta());
    }

    @Override
    public void onTreasureInit(int from, TreasureInitMessage m) {
        int targetPlayer = m.getPlayerID();
        int[] treasures = m.getTreasures();
        playerManager.fetchPlayer(targetPlayer).assignTreasures(treasures);
    }

    @Override 
    public void onPowerUp(int from, PowerUpMessage m) {
        Player user = playerManager.fetchPlayer(m.getUserId());
        PowerUp power = m.getPowerUp();
        switch(m.getActionType()) {
            case ACTIVATE -> {
                if (user == playerManager.getYourself()) {
                    movement += 2;
                    findAvailablePaths();
                }
                
            }
            case COLLECT -> {
                user.collectPowerup(power);
                Tile powerTile = board.getPlayerPosition(user).tile();
                powerTile.removePowerup();
            }
        }
    }

    @Override 
    public void onPowerUpPlaced(int from, PowerUpPlacedMessage m) {
        PowerUpTileInfo placement = m.getPlacement();
        board.placePowerUp(placement);
    }

    // Simple communication dictionary for communicating between server and clients
    // Client receiver
    private void handleMessage(String line) {
        try {
            Message msg = Message.deserialize(line);
            System.out.println("Message received of type " + msg.getCategory());
            dispatcher.accept(msg);
        }
        catch (MessageDeserializationException e) {
            System.err.println("Bad message from server: " + line + " (" + e + ")");
        }
    }

    public void setDispatcher(Consumer<Message> dispatcher) {
        this.dispatcher = dispatcher;
    }

    private void findAvailablePaths() {
        Set<Vector2> visited = board.pathFind(board.getPlayerPosition(playerManager.getYourself()).pos(), movement);
        List<Tile> tiles = visited.stream()
            .map(board::fetchTile)
            .toList();
        eligibleMovement.addAll(tiles);
        ui.selectTiles(new ArrayList<>(tiles));
    }


    private void checkForDeath(){
        if(server == null) return;
        for(Player player : playerManager){
            // A respawn for this player is already on its way, don't send another
            if (respawning.contains(player.getID())) continue;
            for(Enemy enemy : enemyManager){

                if (board.getPlayerPosition(player).equals(board.getEnemyPosition(enemy))){
                    System.out.println("COLLISION! Player " + player.getID() + " hit Enemy " + enemy.id());
                    TileInfo target = 
                        board.randomTile(List.of(not(info -> board.enemyWithinOneTile(info.pos()))))
                        .orElseGet(board::randomTile);
                    System.out.println("RESPAWNING PLAYER");

                    respawning.add(player.getID());
                    client.send(new PlayerRespawnedMessage(player.getID(), target.tile().getID()));
                    client.send(new TreasureMessage(player.getID(), Delta.LOSE));
                    break;
                }
            }
        }
    }


    private void moveEnemies(){
        if(server != null){
            System.out.println("MOVING ENEMIES");
            for(Enemy enemy : enemyManager){
                System.out.println("Moving Enemy: " + enemy.id());
                Vector2 target = enemy.move(board);
                client.send(new EnemyMovedMessage(enemy.id(), board.fetchTile(target).getID()));
            }
        }
    }

    private void generateRandomMovement() {
        movement = ThreadLocalRandom.current().nextInt(1, 7);
        findAvailablePaths();
    }

    private void updateStep(TurnStep newStep) {
        step = newStep;
        turnStepLabel.setText(step.name().toLowerCase());
    }

    private void handleTurnStep(TurnStep newStep) {
        switch(newStep) {
            case SHIFTING -> {
                // In the future, you could put an animation for the arrows here
                // to indicate that they can be clicked
            }
            case MOVING -> {
                generateRandomMovement();
            }
        }
    }

    private void landedOnTreasure(Player p, int treasure) {
        System.out.println("Landed on treasure " + (treasure + 1));
        if (p.canCollectTreasure(treasure)) {
            client.send(new TreasureMessage(myId, Delta.COLLECT));
        }
    }
    private Enemy findEnemyByID(int id) {
        for (Enemy e: enemyManager) {
            if (e != null && e.id() == id) {
                return e;
            }
        }
        throw new IllegalArgumentException("Failed to find enemy with id " + id);
    }

    private void landedOnPowerUp(Player player, PowerUp powerUp) {
        if (!player.powerUpInventoryFull()) {
            client.send(new PowerUpMessage(powerUp, player.getID(), PowerUpAction.COLLECT));
        }
    }

    private void handlePowerClick(int slot, PowerUp powerUp) {
        Player you = playerManager.getYourself();
        if (turnId != you.getID() || step != TurnStep.MOVING) { return; }

        you.usePowerUp(slot);
        client.send(new PowerUpMessage(powerUp, you.getID(), PowerUpAction.ACTIVATE));
    }

    private boolean canMoveOnto(Tile tile) {
        return eligibleMovement.contains(tile) && (devMode || (myTurn() && step == TurnStep.MOVING));
    }

    private void handleTileClick(int targetID) {
        Tile target = board.fetchTile(targetID).tile();
        if (!canMoveOnto(target)) { return; }

        Player player = playerManager.getYourself();
        client.send(new PlayerMovedMessage(target.getID()));
        target.getTreasure().ifPresent(treasure -> landedOnTreasure(player, treasure));
        target.getPowerup().ifPresent(powerUp -> landedOnPowerUp(player, powerUp));
    }

    private void handleArrowClick(ShiftID sid) {
        if ((!myTurn() || step != TurnStep.SHIFTING) && !devMode) { return; }
        client.send(new ShiftMessage(sid));
    }


    private void clearHighlights() {
        ui.unselectAllTiles();
        eligibleMovement.clear();
    }


    private void endGame(String withMessage) {
        status = "Game has ended";
        STAGE.clear();
        var exitScreen = new FullScreenPopUpUI(withMessage, "Exit", Gdx.app::exit);
        exitScreen.show();

        List<LeaderboardEntry> entries = buildLeaderboardEntries();
        leaderboardUI.setEntries(entries);
        leaderboardUI.show();
    }

    private List<LeaderboardEntry> buildLeaderboardEntries() {
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (Player player : playerManager) {
            if (player == null) continue;
            String name = "Player " + getPlayerDisplayID(player.getID());
            Color tint = pawnTintFor(player);
            String colorName = pawnColorNameFor(player);

            // Replace these placeholder calculations with your Player getters (e.g., captured count / score)
            int treasuresCaptured = Math.max(0, TreasureManager.TREASURE_COUNT - player.getTreasureCount());
            int overallScore = treasuresCaptured * 100;

            entries.add(new LeaderboardEntry(name, colorName, tint, treasuresCaptured, overallScore, false));
        }

        if (entries.isEmpty()) {
            entries.add(new LeaderboardEntry("Player 1", "Blue", Color.ROYAL, 6, 1400, false));
            entries.add(new LeaderboardEntry("Player 2", "Green", Color.FOREST, 4, 1100, false));
            entries.add(new LeaderboardEntry("Player 3", "Yellow", Color.GOLD, 2, 750, false));
            entries.add(new LeaderboardEntry("Player 4", "Red", Color.SCARLET, 1, 300, true));
            return entries;
        }

        entries.sort(Comparator.comparingInt(LeaderboardEntry::getOverallScore).reversed());

        // Mark lowest score entry with the Last Place Award
        int minScore = entries.stream().mapToInt(LeaderboardEntry::getOverallScore).min().orElse(0);
        List<LeaderboardEntry> marked = new ArrayList<>(entries.size());
        boolean lastPlaceAssigned = false;
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntry e = entries.get(i);
            boolean isLast = !lastPlaceAssigned && i == entries.size() - 1 && e.getOverallScore() == minScore;
            if (isLast) lastPlaceAssigned = true;
            marked.add(new LeaderboardEntry(
                e.getPlayerName(),
                e.getPawnColorName(),
                e.getPawnTint(),
                e.getTreasuresCaptured(),
                e.getOverallScore(),
                isLast
            ));
        }
        return marked;
    }

    private Color pawnTintFor(Player player) {
        return switch (player.getStartingCorner()) {
            case TOP_LEFT -> Color.ROYAL;
            case TOP_RIGHT -> Color.SCARLET;
            case BOTTOM_LEFT -> Color.FOREST;
            case BOTTOM_RIGHT -> Color.GOLD;
        };
    }

    private String pawnColorNameFor(Player player) {
        return switch (player.getStartingCorner()) {
            case TOP_LEFT -> "Blue";
            case TOP_RIGHT -> "Red";
            case BOTTOM_LEFT -> "Green";
            case BOTTOM_RIGHT -> "Yellow";
        };
    }


    private boolean playerWon(Player p) {
        return p.getTreasureCount() == 0 && board.playerOnPosition(p, getPlayerStartPos(p));
    }

    private Vector2 getPlayerStartPos(Player player) {
        return board.cornerToGrid(player.getStartingCorner());
    }

    private int getPlayerDisplayID(int fromId) {
        return ++fromId;
    }

    // Debugging
    int getMyId() { return myId; }
}
