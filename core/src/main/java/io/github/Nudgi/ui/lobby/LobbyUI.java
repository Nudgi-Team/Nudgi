package io.github.Nudgi.ui.lobby;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.fadeOut;
import static com.badlogic.gdx.scenes.scene2d.actions.Actions.moveTo;
import static com.badlogic.gdx.scenes.scene2d.actions.Actions.run;
import static com.badlogic.gdx.scenes.scene2d.actions.Actions.sequence;
import static io.github.Nudgi.ui.StageManager.VIEW;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.ui.Showable;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.UIService;
import io.github.Nudgi.ui.listeners.OnClickListener;

public class LobbyUI implements Disposable, Showable {
    private final Texture buttonTexture = new Texture("Tiles/EmptyTile.png");

    private final Label titleLabel = UIService.createLabel("Nudgi");
    private final Label lobbyLabel = UIService.createLabel("Host a game or join a friend.");
    private final Label hostHeading = UIService.createLabel("Host a game");
    private final Label joinHeading = UIService.createLabel("Join a game");
    private final Label hostAddressLabel = UIService.createLabel("Your IP address will appear here after hosting.");
    private final Label joinHintLabel = UIService.createLabel("Enter the host's IP address.");
    private final Label playerCountLabel = UIService.createLabel(null);
    private final TextField addressField = UIService.createTextField("Host IP address");
    private final TextButton devModeButton = UIService.createTextButton("DevMode", buttonTexture, null, null);
    private final TextButton startButton = UIService.createTextButton("Start", buttonTexture, null, null);
    private final TextButton hostButton = UIService.createTextButton("Host");
    private final TextButton joinButton = UIService.createTextButton("Join");
    private final Image hostPanel = new Image(UIService.createColorDrawable(new Color(0.22f, 0.23f, 0.29f, 0.92f)));
    private final Image joinPanel = new Image(UIService.createColorDrawable(new Color(0.22f, 0.23f, 0.29f, 0.92f)));
    private final Group hostGroup = new Group();
    private final Group joinGroup = new Group();

    private final OnClickListener devModeClicker = new OnClickListener();
    private final OnClickListener startClicker = new OnClickListener();
    private final OnClickListener hostClicker = new OnClickListener();
    private final OnClickListener joinClicker = new OnClickListener();

    private final PlayerManager playerManager;
    private final float panelWidth;
    private final float panelY;
    private boolean optionSelected;

    public LobbyUI(PlayerManager playerManager) {
        this.playerManager = playerManager;
        float worldWidth = VIEW.getWorldWidth();
        float worldHeight = VIEW.getWorldHeight();
        panelWidth = worldWidth * 0.36f;
        float panelHeight = worldHeight * 0.54f;
        panelY = worldHeight * 0.14f;
        float hostPanelX = worldWidth * 0.10f;
        float joinPanelX = worldWidth * 0.54f;

        titleLabel.setFontScale(1.5f);
        titleLabel.setAlignment(Align.center);
        titleLabel.setSize(worldWidth, titleLabel.getPrefHeight());
        titleLabel.setPosition(0, worldHeight * 0.85f);

        lobbyLabel.setFontScale(0.8f);
        centerLabel(lobbyLabel, worldHeight * 0.77f, worldWidth);

        hostGroup.setBounds(hostPanelX, panelY, panelWidth, panelHeight);
        joinGroup.setBounds(joinPanelX, panelY, panelWidth, panelHeight);
        hostPanel.setBounds(0, 0, panelWidth, panelHeight);
        joinPanel.setBounds(0, 0, panelWidth, panelHeight);
        hostGroup.addActor(hostPanel);
        joinGroup.addActor(joinPanel);

        stylePanelHeading(hostHeading, panelWidth, worldHeight * 0.60f - panelY);
        stylePanelHeading(joinHeading, panelWidth, worldHeight * 0.60f - panelY);
        hostGroup.addActor(hostHeading);
        joinGroup.addActor(joinHeading);

        hostButton.setBounds(worldWidth * 0.09f, worldHeight * 0.31f, worldWidth * 0.18f, worldHeight * 0.08f);
        hostButton.addListener(hostClicker);
        styleActionButton(hostButton, new Color(0.20f, 0.55f, 0.40f, 1f));
        hostGroup.addActor(hostButton);

        hostAddressLabel.setFontScale(0.7f);
        hostAddressLabel.setAlignment(Align.center);
        hostAddressLabel.setWrap(true);
        hostAddressLabel.setBounds(worldWidth * 0.025f, worldHeight * 0.12f, panelWidth - worldWidth * 0.05f,
            worldHeight * 0.15f);
        hostAddressLabel.setColor(Color.LIGHT_GRAY);
        hostGroup.addActor(hostAddressLabel);

        playerCountLabel.setFontScale(0.85f);
        playerCountLabel.setAlignment(Align.center);
        playerCountLabel.setSize(panelWidth, playerCountLabel.getPrefHeight());
        playerCountLabel.setPosition(0, worldHeight * 0.03f);
        hostGroup.addActor(playerCountLabel);
        playerManager.onPlayerAdded(_1 -> update(), false);
        playerManager.onPlayerRemoved(_1 -> update(), false);

        addressField.setSize(panelWidth - worldWidth * 0.05f, worldHeight * 0.075f);
        addressField.setPosition(worldWidth * 0.025f, worldHeight * 0.31f);
        joinGroup.addActor(addressField);

        joinHintLabel.setFontScale(0.65f);
        centerLabel(joinHintLabel, worldHeight * 0.35f - panelY, panelWidth);
        joinGroup.addActor(joinHintLabel);
        joinButton.setBounds(worldWidth * 0.12f, worldHeight * 0.11f, worldWidth * 0.12f, worldHeight * 0.08f);
        joinButton.addListener(joinClicker);
        styleActionButton(joinButton, new Color(0.25f, 0.43f, 0.72f, 1f));
        joinGroup.addActor(joinButton);

        devModeButton.setPosition(worldWidth * 0.84f, worldHeight * 0.035f);
        devModeButton.setSize(worldWidth * 0.12f, worldHeight * 0.07f);
        devModeButton.addListener(devModeClicker);
        UIService.modifyTextButtonStyle(devModeButton, style -> style.fontColor = Color.BLUE);

        startButton.setPosition(worldWidth * 0.43f, worldHeight * 0.035f);
        startButton.setSize(worldWidth * 0.14f, worldHeight * 0.07f);
        startButton.addListener(startClicker);
        startButton.setVisible(false);
        UIService.modifyTextButtonStyle(startButton, style -> style.fontColor = Color.BLACK);
    }

    private void stylePanelHeading(Label label, float panelWidth, float y) {
        label.setFontScale(1.05f);
        label.setAlignment(Align.center);
        label.setSize(panelWidth, label.getPrefHeight());
        label.setPosition(0, y);
    }

    private void centerLabel(Label label, float y, float width) {
        label.setAlignment(Align.center);
        label.setSize(width, label.getPrefHeight());
        label.setPosition(0, y);
    }

    private void styleActionButton(TextButton button, Color color) {
        UIService.modifyTextButtonStyle(button, style -> {
            style.up = UIService.createColorDrawable(color);
            style.down = UIService.createColorDrawable(color.cpy().mul(0.75f));
            style.over = UIService.createColorDrawable(color.cpy().mul(1.15f));
            style.fontColor = Color.WHITE;
        });
    }

    private void update() {
        playerCountLabel.setText(playerManager.numPlayers() + " players");
        playerCountLabel.setHeight(playerCountLabel.getPrefHeight());
        toggleStartButton(playerManager.getYourself().isHost() && playerManager.numPlayers() >= 2);
    }

    private void toggleStartButton(boolean visible) {
        startButton.setVisible(visible);
    }

    @Override
    public void show() {
        StageManager.addActors(
            hostGroup, joinGroup, titleLabel, lobbyLabel, devModeButton, startButton);
    }

    @Override
    public void dispose() {
        buttonTexture.dispose();
    }

    public void onDevModeClick(Runnable listener) {
        devModeClicker.switchAction(_1 -> {
            focusPanel(hostGroup, joinGroup, false);
            listener.run();
        });
    }

    public void onStartClick(Runnable listener) {
        startClicker.switchAction(_1 -> listener.run());
    }

    public void onHostClick(Runnable listener) {
        hostClicker.switchAction(_1 -> {
            selectHost();
            listener.run();
        });
    }

    public void onJoinClick(Consumer<String> listener) {
        joinClicker.switchAction(_1 -> {
            focusPanel(joinGroup, hostGroup, true);
            listener.accept(addressField.getText().trim());
        });
    }

    public void showHostAddresses(List<String> addresses) {
        hostButton.setVisible(false);
        hostAddressLabel.setText(addresses.isEmpty()
            ? "No local IP address found. Try 127.0.0.1."
            : "Share this IP with friends:\n" + String.join("\n", addresses));
    }

    public void waitingMode() {
        lobbyLabel.setText("Waiting for players...");
    }

    public void selectHost() {
        focusPanel(hostGroup, joinGroup, false);
    }

    private void focusPanel(Group selected, Group other, boolean joining) {
        if (optionSelected) {
            return;
        }

        optionSelected = true;
        other.setTouchable(Touchable.disabled);
        devModeButton.setVisible(false);
        if (joining) {
            startButton.setVisible(false);
        }

        selected.addAction(moveTo((VIEW.getWorldWidth() - panelWidth) / 2f, panelY, 0.3f, Interpolation.sine));
        other.addAction(sequence(
            fadeOut(0.2f, Interpolation.sine),
            run(() -> other.setVisible(false))));
    }
}
