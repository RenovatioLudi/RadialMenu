package gtnhqol.radialmenu.legacy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/** The original's font calls on the game's font. */
public final class FontRenderer {

    public static final FontRenderer INSTANCE = new FontRenderer();

    public final int FONT_HEIGHT = 9;

    private FontRenderer() {}

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    /** A color with no alpha is opaque, as 1.7.10 reads it. */
    static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public int drawString(String text, int x, int y, int color) {
        Gfx.text(text, x, y, opaque(color), false);
        return x + getStringWidth(text);
    }

    public int drawStringWithShadow(String text, int x, int y, int color) {
        Gfx.text(text, x, y, opaque(color), true);
        return x + getStringWidth(text) + 1;
    }

    public int getStringWidth(String text) {
        return text == null ? 0 : font().width(text);
    }

    public int getCharWidth(char c) {
        return font().width(String.valueOf(c));
    }

    public String trimStringToWidth(String text, int width) {
        return font().plainSubstrByWidth(text, Math.max(0, width));
    }

    public String trimStringToWidth(String text, int width, boolean fromEnd) {
        return font().plainSubstrByWidth(text, Math.max(0, width), fromEnd);
    }

    public List<String> listFormattedStringToWidth(String text, int width) {
        List<String> lines = new ArrayList<>();
        for (FormattedText line : font().getSplitter().splitLines(text, Math.max(1, width), Style.EMPTY)) {
            //#if <=26.3
            lines.add(line.getString());
            //#else
            lines.add(line.getString(Integer.MAX_VALUE));
            //#endif
        }
        return lines;
    }
}
