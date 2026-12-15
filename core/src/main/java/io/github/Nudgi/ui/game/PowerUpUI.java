package io.github.Nudgi.ui.game;

import static io.github.Nudgi.entities.player.Player.POWER_SLOT_COUNT;

import java.util.function.BiConsumer;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.utils.Disposable;

import io.github.Nudgi.entities.PowerUp;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.entities.player.Player.PowerUpSlotChange;
import io.github.Nudgi.ui.Showable;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.listeners.OnClickListener;

public final class PowerUpUI implements Disposable, Showable {
    private final Texture slotTexture = new Texture("InventorySlot.png");
    private final Texture powerTexture = new Texture("Powerup.png");

    private final Stack[] powerUpSlots = new Stack[POWER_SLOT_COUNT];
    private final Image[] slotImages = new Image[POWER_SLOT_COUNT];
    private final OnClickListener[] powerUpListeners = new OnClickListener[POWER_SLOT_COUNT];
    private final Image[] powerUpImages = new Image[POWER_SLOT_COUNT];

    private final Player you;

    public PowerUpUI(PlayerManager playerManager) {
        you = playerManager.getYourself();
        Vector2 worldSize = StageManager.getWorldSize();
        for (int i = 0; i < powerUpSlots.length; i++) {
            powerUpListeners[i] = new OnClickListener();
            slotImages[i] = new Image(slotTexture);
            powerUpSlots[i] = new Stack();
            powerUpSlots[i].setPosition(0, worldSize.y * (0.4f + i*0.1f));
            float slotSize = Math.min(worldSize.x, worldSize.y) * 0.1f;
            powerUpSlots[i].setSize(slotSize, slotSize);
            powerUpSlots[i].addListener(powerUpListeners[i]);
            powerUpSlots[i].addActor(slotImages[i]);
        }
        you.addPowerUpListener(this::update);
    }

    private void spawnPower(int slotID, PowerUp power) {
        powerUpImages[slotID] = new Image(powerTexture);
        powerUpSlots[slotID].addActor(powerUpImages[slotID]);
    }

    private void removePower(int slotID) {
        powerUpSlots[slotID].removeActor(powerUpImages[slotID]);
        powerUpImages[slotID] = null;
    }

    private void update(PowerUpSlotChange change) {
        switch(change.changeType()) {
            case COLLECTED -> spawnPower(change.slot(), change.powerUp());
            case USED -> removePower(change.slot());
        }
    }

    private void addPowerUpListener(int slot, BiConsumer<Integer, PowerUp> listener) {
        powerUpListeners[slot].chainAction(_1 -> you.getPowerupInSlot(slot)
            .ifPresent(power -> listener.accept(slot, power))
        );
    }

    /**
     * Automatically filters scenarios where no power up exists
     * in the slot.
     */
    public void onPowerUpClicked(BiConsumer<Integer, PowerUp> listener) {
        for (int i = 0; i < powerUpListeners.length; i++) {
            addPowerUpListener(i, listener);
        }
    }

    @Override
    public void show() {
        StageManager.addActors(powerUpSlots);
    }

    @Override
    public void dispose() {
        slotTexture.dispose();
        powerTexture.dispose();
    }
}
