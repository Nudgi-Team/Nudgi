package io.github.Nudgi.ui;

import static io.github.Nudgi.ui.StageManager.VIEW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Null;
/**
 * An assortment of methods allowing for easy ways of manipulating and creating TextButton
 * and Label objects. The creation methods within this class all use a default style
 * for creation, which has the following properties:
 * <ul>
 * <li>The style uses a high-resolution Roboto font.</li>
 * <li>The style defaults to a color of {@code Color.WHITE}.</li>
 * </ul>
 */
public final class UIService {
    private static final TextButtonStyle DEFAULT_BUTTON_STYLE = new TextButtonStyle();
    private static final LabelStyle DEFAULT_LABEL_STYLE = new LabelStyle();
    private static final List<BitmapFont> GENERATED_FONTS = new ArrayList<>();
    private static final FreeTypeFontGenerator FONT_GENERATOR =
        new FreeTypeFontGenerator(Gdx.files.internal("Fonts/Roboto.ttf"));
    private static final Texture PIXEL_TEXTURE = createPixelTexture();

    static {
        DEFAULT_BUTTON_STYLE.fontColor = Color.WHITE;
        DEFAULT_LABEL_STYLE.fontColor = Color.WHITE;
    }
    
    private UIService() {}

    public static TextButton createTextButton(@Null String message) {
        TextButtonStyle style = new TextButtonStyle(DEFAULT_BUTTON_STYLE);
        style.font = createFont();
        return new TextButton(message, style);
    }

    public static TextField createTextField(@Null String message) {
        TextFieldStyle style = new TextFieldStyle();
        style.font = createFont();
        style.fontColor = Color.WHITE;
        style.messageFontColor = new Color(0.75f, 0.78f, 0.82f, 1f);

        TextureRegionDrawable background = new TextureRegionDrawable(PIXEL_TEXTURE);
        background.setLeftWidth(12f);
        background.setRightWidth(12f);
        background.setTopHeight(6f);
        background.setBottomHeight(6f);
        style.background = background.tint(new Color(0.12f, 0.14f, 0.18f, 0.95f));
        style.focusedBackground = background.tint(new Color(0.18f, 0.23f, 0.32f, 1f));
        style.cursor = new TextureRegionDrawable(PIXEL_TEXTURE);
        style.selection = new TextureRegionDrawable(PIXEL_TEXTURE).tint(new Color(0.25f, 0.45f, 0.75f, 0.8f));

        TextField textField = new TextField("", style);
        textField.setMessageText(message);
        return textField;
    }

    public static Drawable createColorDrawable(Color color) {
        return new TextureRegionDrawable(PIXEL_TEXTURE).tint(color);
    }

    /**
     * Any of the parameters may be null.
     * Creates a new TextButton with the specified message and textures.
     * @param message
     * @param up the texture to display when the button is unchecked. 
     * Also displayed by default if either down or checked are not specified
     * and would be displayed.
     * @param down the texture to display only when the button is currently being held down.
     * @param checked the texture to display only when the button is checked.
     * @return the new TextButton.
     * @see com.badlogic.gdx.scenes.scene2d.ui.Button
     */
    public static TextButton createTextButton(@Null String message, @Null Texture up, @Null Texture down, @Null Texture checked) {
        TextButton textButton = createTextButton(message);
        
        modifyTextButtonStyle(textButton, style -> {            
            style.up = (up == null) ? null : new TextureRegionDrawable(up);
            style.down = (down == null) ? null : new TextureRegionDrawable(down);
            style.checked = (checked == null) ? null : new TextureRegionDrawable(checked);
        });
        return textButton;
    }

    /**
     * Creates a new Label with the given message.
     * @param message
     * @return the new Label.
     */
    public static Label createLabel(@Null String message) {
        LabelStyle style = new LabelStyle(DEFAULT_LABEL_STYLE);
        style.font = createFont();
        return new Label(message, style);
    }

    private static BitmapFont createFont() {
        FreeTypeFontParameter parameter = new FreeTypeFontParameter();
        parameter.size = 30;
        parameter.minFilter = TextureFilter.Linear;
        parameter.magFilter = TextureFilter.Linear;

        BitmapFont font = FONT_GENERATOR.generateFont(parameter);
        font.setUseIntegerPositions(false);
        font.getData().setScale(0.5f);
        GENERATED_FONTS.add(font);
        return font;
    }

    private static Texture createPixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    public static void dispose() {
        GENERATED_FONTS.forEach(BitmapFont::dispose);
        GENERATED_FONTS.clear();
        FONT_GENERATOR.dispose();
        PIXEL_TEXTURE.dispose();
    }

    /**
     * Same as {@link #createLabel(String)},
     * except it also adds the given background texture to it.
     * @param message
     * @param background
     * @return the new Label.
     */
    public static Label createLabel(@Null String message, Texture background) {
        Label label = createLabel(message);
        modifyLabelStyle(label, style -> style.background = new TextureRegionDrawable(background));
        return label;
    }

    public static void modifyLabelStyle(Label onLabel, Consumer<LabelStyle> action) {
        LabelStyle style = onLabel.getStyle();
        action.accept(style);
        onLabel.setStyle(style);
    }

    public static void modifyTextButtonStyle(TextButton button, Consumer<TextButtonStyle> action) {
        TextButtonStyle style = button.getStyle();
        action.accept(style);
        button.setStyle(style);
    }

    public static void centerWidget(Widget a, boolean centerX, boolean centerY) {
        if (centerX) {
            a.setX(VIEW.getWorldWidth()/2 - Math.min(a.getPrefWidth()/2, VIEW.getWorldWidth()/2.1f));
        }
        if (centerY) {
            a.setY(VIEW.getWorldHeight()/2 - Math.min(a.getPrefHeight()/2, VIEW.getWorldHeight()/2.1f));
        }
    }
}
