package gtnhqol.radialmenu.legacy;

import net.minecraft.client.Minecraft;

/** Forge's button: the vanilla art cut into nine pieces, so it keeps its border at any size. */
public class GuiButtonExt extends GuiButton {

    /** A label colour of its own, or 0 for the usual ones. */
    public int labelColor;

    public GuiButtonExt(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    //#if <=1.20.1
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");

    @Override
    protected void drawFace(int state, int x, int y, int faceWidth, int faceHeight) {
        int v = 46 + state * 20;
        // Borders of the 200x20 art: two pixels at the top and sides, three at the bottom.
        row(v, 2, x, y, faceWidth, 2);
        for (int done = 0; done < faceHeight - 5; done += 15) {
            row(v + 2, Math.min(15, faceHeight - 5 - done), x, y + 2 + done, faceWidth, Math.min(15, faceHeight - 5 - done));
        }
        row(v + 17, 3, x, y + faceHeight - 3, faceWidth, 3);
    }

    private static void row(int v, int sourceHeight, int x, int y, int width, int height) {
        piece(0, v, sourceHeight, x, y, 2, height);
        for (int done = 0; done < width - 4; done += 196) {
            int part = Math.min(196, width - 4 - done);
            piece(2, v, sourceHeight, x + 2 + done, y, part, height);
        }
        piece(198, v, sourceHeight, x + width - 2, y, 2, height);
    }

    private static void piece(int u, int v, int sourceHeight, int x, int y, int width, int height) {
        Gfx.texture(WIDGETS, x, y, width, height, u / 256.0F, v / 256.0F, (u + width) / 256.0F,
            (v + sourceHeight) / 256.0F, -1);
    }
    //#endif

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        field_146123_n = contains(mouseX, mouseY);
        drawFace(getHoverState(field_146123_n), xPosition, yPosition, width, height);
        drawLabel(FontRenderer.INSTANCE);
    }

    protected int textColor() {
        if (labelColor != 0) return 0xFF000000 | labelColor;
        return !enabled ? 0xFFA0A0A0 : field_146123_n ? 0xFFFFFFA0 : 0xFFE0E0E0;
    }

    protected void drawLabel(FontRenderer font) {
        String text = fit(font, displayString, width - 6);
        font.drawStringWithShadow(text, xPosition + width / 2 - font.getStringWidth(text) / 2,
            yPosition + (height - 8) / 2, textColor());
    }

    protected static String fit(FontRenderer font, String text, int room) {
        int dots = font.getStringWidth("...");
        if (font.getStringWidth(text) <= room || font.getStringWidth(text) <= dots) return text;
        return font.trimStringToWidth(text, room - dots).trim() + "...";
    }
}
