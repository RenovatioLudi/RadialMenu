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
        // As 1.7.10 does, a colour or style in force at the end of a line is written again at the start of the next.
        String carried = "";
        for (FormattedText line : font().getSplitter().splitLines(text, Math.max(1, width), Style.EMPTY)) {
            //#if <=26.3
            String plain = carried + line.getString();
            //#else
            String plain = carried + line.getString(Integer.MAX_VALUE);
            //#endif
            lines.add(plain);
            carried = formatAtEnd(plain);
        }
        return lines;
    }

    private static String formatAtEnd(String text) {
        String format = "";
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != '\u00a7') continue;
            char code = Character.toLowerCase(text.charAt(++i));
            if ("0123456789abcdef".indexOf(code) >= 0) format = "\u00a7" + code;
            else if (code == 'r') format = "";
            else if ("klmno".indexOf(code) >= 0) format += "\u00a7" + code;
        }
        return format;
    }
}
