package io.github.Nudgi.ui.lobby;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

import io.github.Nudgi.entities.player.LeaderboardEntry;
import io.github.Nudgi.ui.Showable;
import io.github.Nudgi.ui.StageManager;
import io.github.Nudgi.ui.UIService;

public class LeaderboardUI implements Showable, Disposable {
    private final Table root = new Table();
    private final Table rowsTable = new Table();
    private final Texture cardBgTexture;
    private final Texture headerBgTexture;
    private final Texture lastPlaceBgTexture;
    private final Texture pawnTexture;

    public LeaderboardUI() {
        root.setFillParent(true);
        root.pad(24f);

        this.cardBgTexture = createSolidTexture(new Color(0.11f, 0.13f, 0.18f, 0.94f));
        this.headerBgTexture = createSolidTexture(new Color(0.18f, 0.22f, 0.30f, 0.98f));
        this.lastPlaceBgTexture = createSolidTexture(new Color(0.32f, 0.13f, 0.15f, 0.95f));
        this.pawnTexture = new Texture(Gdx.files.internal("Player.png"));

        Table panel = new Table();
        panel.setBackground(new TextureRegionDrawable(new TextureRegion(cardBgTexture)));
        panel.pad(20f);

        Label titleLabel = UIService.createLabel("NUDGI FINAL LEADERBOARD");
        titleLabel.setAlignment(Align.center);
        panel.add(titleLabel).growX().padBottom(14f).row();

        Table headerRow = new Table();
        headerRow.setBackground(new TextureRegionDrawable(new TextureRegion(headerBgTexture)));
        headerRow.pad(10f);
        addHeaderCell(headerRow, "RANK / PLAYER", 180f);
        addHeaderCell(headerRow, "PAWN", 130f);
        addHeaderCell(headerRow, "TREASURES", 120f);
        addHeaderCell(headerRow, "SCORE", 110f);
        addHeaderCell(headerRow, "AWARD", 190f);
        panel.add(headerRow).growX().padBottom(8f).row();

        rowsTable.top().defaults().pad(5f).growX();
        ScrollPane scrollPane = new ScrollPane(rowsTable);
        scrollPane.setFadeScrollBars(false);
        panel.add(scrollPane).width(760f).height(260f);

        root.add(panel).center();
    }

    public void setEntries(List<LeaderboardEntry> entries) {
        rowsTable.clearChildren();

        int rank = 1;
        for (LeaderboardEntry entry : entries) {
            Table row = new Table();
            Texture bg = entry.isLastPlace() ? lastPlaceBgTexture : headerBgTexture;
            row.setBackground(new TextureRegionDrawable(new TextureRegion(bg)));
            row.pad(10f);

            Label playerLabel = UIService.createLabel("#" + rank + "  " + entry.getPlayerName());
            playerLabel.setAlignment(Align.left);
            row.add(playerLabel).width(180f).left();

            Table pawnCell = new Table();
            Image pawnIcon = new Image(new TextureRegionDrawable(new TextureRegion(pawnTexture)));
            pawnIcon.setColor(entry.getPawnTint());
            Label colorLabel = UIService.createLabel(entry.getPawnColorName());
            pawnCell.add(pawnIcon).size(24f, 24f).padRight(8f);
            pawnCell.add(colorLabel).left();
            row.add(pawnCell).width(130f).left();

            Label treasuresLabel = UIService.createLabel(String.valueOf(entry.getTreasuresCaptured()));
            treasuresLabel.setAlignment(Align.center);
            row.add(treasuresLabel).width(120f);

            Label scoreLabel = UIService.createLabel(String.valueOf(entry.getOverallScore()));
            scoreLabel.setAlignment(Align.center);
            row.add(scoreLabel).width(110f);

            String awardText = entry.isLastPlace() ? "[LAST PLACE AWARD]" : "-";
            Label awardLabel = UIService.createLabel(awardText);
            awardLabel.setAlignment(Align.center);
            if (entry.isLastPlace()) {
                awardLabel.setColor(Color.GOLD);
            }
            row.add(awardLabel).width(190f);

            rowsTable.add(row).row();
            rank++;
        }
    }

    private void addHeaderCell(Table headerRow, String text, float width) {
        Label label = UIService.createLabel(text);
        label.setAlignment(Align.center);
        headerRow.add(label).width(width);
    }

    private Texture createSolidTexture(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    @Override
    public void show() {
        if (!StageManager.STAGE.getActors().contains(root, true)) {
            StageManager.STAGE.addActor(root);
        }
        root.setVisible(true);
        root.toFront();
    }

    public void hide() {
        root.setVisible(false);
    }

    @Override
    public void dispose() {
        root.remove();
        cardBgTexture.dispose();
        headerBgTexture.dispose();
        lastPlaceBgTexture.dispose();
        pawnTexture.dispose();
    }
}