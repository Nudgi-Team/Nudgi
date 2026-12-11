package io.github.Nudgi.ui.game;


import static com.badlogic.gdx.scenes.scene2d.actions.Actions.run;
import static com.badlogic.gdx.scenes.scene2d.actions.Actions.scaleTo;
import static com.badlogic.gdx.scenes.scene2d.actions.Actions.sequence;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import com.badlogic.gdx.utils.Scaling;
import io.github.Nudgi.entities.player.Player;
import io.github.Nudgi.entities.player.PlayerManager;
import io.github.Nudgi.ui.Showable;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.UIService;
import io.github.Nudgi.util.Corner;


public final class TreasureUI implements Showable, Disposable {
    // Sizes are fractions of the world size or card size; tweak to taste
    private static final float CARD_HEIGHT = 0.15f;   // of world height
    private static final float MARGIN = 0.02f;        // of world height
    private static final float SPREAD_STEP = 0.35f;   // of card width
    private static final float MAX_SPREAD = 0.20f;    // of world width
    private static final float FLIP_HALF_TIME = 0.15f;

    private final Group[] stacks;
    private final PlayerManager playerManager;
    private final Map<String, Texture> textures = new HashMap<>();

    public TreasureUI(PlayerManager playerManager) {

        this.playerManager = playerManager;
        stacks = new Group[playerManager.numPlayers()];
        for (int i = 0; i < stacks.length; i++) {
            Player player = playerManager.fetchPlayer(i);
            CardStack stack = new CardStack(player);
            player.addTreasureListener(stack::update);
            stacks[i] = stack.root;
        }
    }

    private static Widget generateTreasureWidget(int treasureKind) {
        String file = "Treasures/treasure" + (treasureKind + 1) + ".png";

        if (!Gdx.files.internal(file).exists()) {
            Label label = UIService.createLabel("T" + (treasureKind + 1));
            label.setFontScale(0.35f);
            label.setAlignment(Align.center);
            label.setColor(Color.YELLOW);
            return label;
        }

        Texture art = new Texture(file);

        Image image = new Image(art);
        image.setScaling(Scaling.fit);

        return image;
    }

    @Override
    public void show() {
        StageManager.addActors(stacks);
    }

    @Override
    public void dispose() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }

    private Texture texture(String file) {
        return textures.computeIfAbsent(file, name -> {
            Texture texture = new Texture(Gdx.files.internal(name));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return texture;
        });
    }

    private class CardStack {
        final Group root = new Group();
        final Player player;
        private int shownCount = -1;
        private Optional<Integer> shownTop = Optional.empty();

        CardStack(Player player) {
            this.player = player;
            root.setTouchable(Touchable.disabled);
            update();
        }

        void update() {
            int count = player.getTreasureCount();
            // Only you get to see your top treasure
            Optional<Integer> top = playerManager.getYourself() == player
                ? player.topTreasure()
                : Optional.empty();

            // Nothing changed, so don't rebuild or replay the flip
            if (count == shownCount && top.equals(shownTop)) return;
            shownCount = count;
            shownTop = top;
            root.clearChildren();
            if (count <= 0) return;

            Vector2 world = StageManager.getWorldSize();
            Texture back = texture("TreasureCard.png");
            float height = world.y * CARD_HEIGHT;
            float width = height * back.getWidth() / back.getHeight();
            float margin = world.y * MARGIN;

            Corner corner = player.getStartingCorner();
            Vector2 side = corner.apply(0.05f, 0.90f);
            boolean onRight = side.x > 0.5f;
            boolean onTop = side.y > 0.5f;

            float startX = onRight ? world.x - margin - width : margin;
            float y = onTop ? world.y - margin - height : margin;
            // Squeeze the cards together if there are a lot of them
            float step = Math.min(width * SPREAD_STEP,
                world.x * MAX_SPREAD / Math.max(1, count - 1));
            if (onRight) step = -step;

            // Later cards draw on top, so the last one is the top card
            for (int i = 0; i < count; i++) {
                Group card = new Group();
                card.setBounds(startX + i * step, y, width, height);
                card.setOrigin(width / 2f, height / 2f);

                Image face = new Image(back);
                face.setSize(width, height);
                card.addActor(face);
                root.addActor(card);

                if (i == count - 1 && top.isPresent()) {
                    flip(card, top.get());
                }
            }
        }

        private Actor createFace(Group card, int number) {
            String file = "Treasures/treasure" + number + ".png";

            if (!Gdx.files.internal(file).exists()) {
                // No art for this treasure, so write "T11" etc. on the card
                Label label = UIService.createLabel(null);
                label.setText("T" + number);
                label.setAlignment(Align.center);
                label.setSize(card.getWidth()*2, card.getHeight()*2);
                return label;
            }

            Texture art = texture(file);
            Image image = new Image(centerCrop(art, card.getWidth() / card.getHeight()));
            image.setSize(card.getWidth(), card.getHeight());
            return image;
        }

        private TextureRegion centerCrop(Texture texture, float targetAspect) {
            TextureRegion region = new TextureRegion(texture);
            float sourceAspect = texture.getWidth() / (float) texture.getHeight();
            if (sourceAspect > targetAspect) {
                float visibleWidth = targetAspect / sourceAspect;
                region.setU((1f - visibleWidth) / 2f);
                region.setU2((1f + visibleWidth) / 2f);
            } else {
                float visibleHeight = sourceAspect / targetAspect;
                region.setV((1f - visibleHeight) / 2f);
                region.setV2((1f + visibleHeight) / 2f);
            }
            return region;
        }

        private void flip(Group card, int value) {
            Actor icon = createFace(card, value + 1);
            icon.setVisible(false);
            card.addActor(icon);

            card.addAction(sequence(
                scaleTo(0f, 1f, FLIP_HALF_TIME),
                run(() -> icon.setVisible(true)),
                scaleTo(1f, 1f, FLIP_HALF_TIME)));
        }
    }
}
