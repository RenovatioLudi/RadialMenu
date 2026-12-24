package gtnhqol.radialmenu.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** 1.7.10's button: the vanilla button art with a centred label. */
public class GuiButton extends Gui {

    //#if <=1.20.1
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    //#endif

    public int id;
    public int xPosition;
    public int yPosition;
    public int width;
    public int height;
    public String displayString;
    public boolean enabled = true;
    public boolean visible = true;
    /** Whether the cursor was over it at the last draw. */
    protected boolean field_146123_n;

    public GuiButton(int id, int x, int y, String text) {
        this(id, x, y, 200, 20, text);
    }

    public GuiButton(int id, int x, int y, int width, int height, String text) {
        this.id = id;
        this.xPosition = x;
        this.yPosition = y;
        this.width = width;
        this.height = height;
        this.displayString = text;
    }

    /** 0 disabled, 1 idle, 2 under the cursor. */
    public int getHoverState(boolean hovered) {
        return !enabled ? 0 : hovered ? 2 : 1;
    }

    protected boolean contains(int mouseX, int mouseY) {
        return mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
    }

    /** The button's face alone, in the given state. */
    protected void drawFace(int state, int x, int y, int faceWidth, int faceHeight) {
        //#if <=1.20.1
        float u = faceWidth / 2.0F / 256.0F;
        float top = (46 + state * 20) / 256.0F;
        float bottom = (46 + state * 20 + faceHeight) / 256.0F;
        Gfx.texture(WIDGETS, x, y, faceWidth / 2, faceHeight, 0, top, u, bottom, -1);
        Gfx.texture(WIDGETS, x + faceWidth / 2, y, faceWidth / 2, faceHeight, 200.0F / 256.0F - u, top,
            200.0F / 256.0F, bottom, -1);
        //#else
        String sprite = state == 0 ? "widget/button_disabled" : state == 2 ? "widget/button_highlighted"
            : "widget/button";
        Gfx.sprite(new ResourceLocation(sprite), x, y, faceWidth, faceHeight);
        //#endif
    }

    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        field_146123_n = contains(mouseX, mouseY);
        drawFace(getHoverState(field_146123_n), xPosition, yPosition, width, height);
        mouseDragged(mc, mouseX, mouseY);
        int color = !enabled ? 0xFFA0A0A0 : field_146123_n ? 0xFFFFFFA0 : 0xFFE0E0E0;
        FontRenderer font = FontRenderer.INSTANCE;
        font.drawStringWithShadow(displayString, xPosition + width / 2 - font.getStringWidth(displayString) / 2,
            yPosition + (height - 8) / 2, color);
    }

    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {}

    public void mouseReleased(int mouseX, int mouseY) {}

    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        return enabled && visible && contains(mouseX, mouseY);
    }

    public void playPressSound() {
        //#if <=26.3
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //#else
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        //#endif
    }
}
