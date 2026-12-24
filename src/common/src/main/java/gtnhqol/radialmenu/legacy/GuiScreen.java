package gtnhqol.radialmenu.legacy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif

/**
 * 1.7.10's screen on the game's screen: the same overridable calls, so the screens above it read like the original's.
 * Input arrives from the game and is handed on in the old shapes.
 */
public abstract class GuiScreen extends Screen {

    protected final Minecraft mc = Minecraft.getInstance();
    public final FontRenderer fontRendererObj = FontRenderer.INSTANCE;
    public final List<GuiButton> buttonList = new ArrayList<>();
    /** The player keeps moving while this screen is up. */
    public boolean allowUserInput;

    private GuiButton selectedButton;
    private long pressedAt;

    protected GuiScreen() {
        super(Component.empty());
    }

    public void initGui() {}

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        for (int i = 0; i < buttonList.size(); i++) {
            buttonList.get(i).drawButton(mc, mouseX, mouseY);
        }
    }

    public void updateScreen() {}

    public void onGuiClosed() {}

    public boolean doesGuiPauseGame() {
        return true;
    }

    /** Whether this screen has anywhere to type, which newer versions have to be told before they send characters. */
    protected boolean takesText() {
        return true;
    }

    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            Mc.open(null);
        }
    }

    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton != 0) return;
        for (int i = 0; i < buttonList.size(); i++) {
            GuiButton button = buttonList.get(i);
            if (button.mousePressed(mc, mouseX, mouseY)) {
                selectedButton = button;
                button.playPressSound();
                actionPerformed(button);
            }
        }
    }

    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        if (selectedButton != null && which == 0) {
            selectedButton.mouseReleased(mouseX, mouseY);
            selectedButton = null;
        }
    }

    protected void mouseClickMove(int mouseX, int mouseY, int mouseButton, long timeSinceClick) {}

    protected void actionPerformed(GuiButton button) {}

    /** The wheel turned: {@link Mouse#getEventDWheel} says which way. */
    public void handleMouseInput() {}

    public void handleKeyboardInput() {
        if (Keyboard.getEventKeyState()) {
            keyTyped(Keyboard.getEventCharacter(), Keyboard.getEventKey());
        }
    }

    /** A screen could call Gui's rectangle by its bare name; {@link Gui#drawRect} does the work. */
    public static void drawRect(int left, int top, int right, int bottom, int color) {
        Gui.drawRect(left, top, right, bottom, color);
    }

    public void drawDefaultBackground() {
        if (mc.level == null) Gui.drawRect(0, 0, width, height, 0xFF000000);
        Gfx.fill(0, 0, width, height, 0xC0101010, 0xD0101010);
    }

    public void drawCenteredString(FontRenderer font, String text, int x, int y, int color) {
        font.drawStringWithShadow(text, x - font.getStringWidth(text) / 2, y, color);
    }

    public void drawString(FontRenderer font, String text, int x, int y, int color) {
        font.drawStringWithShadow(text, x, y, color);
    }

    protected void drawHoveringText(List<String> lines, int mouseX, int mouseY, FontRenderer font) {
        if (lines.isEmpty()) return;
        int widest = 0;
        for (String line : lines) widest = Math.max(widest, font.getStringWidth(line));
        int x = mouseX + 12;
        int y = mouseY - 12;
        int tall = 8;
        if (lines.size() > 1) tall += 2 + (lines.size() - 1) * 10;
        // Flipped, it sits as far left of the cursor as it did right of it, as in GTNH.
        if (x + widest > width) x -= 24 + widest;
        if (y + tall + 6 > height) y = height - tall - 6;

        Gfx.topLayer();
        int fill = 0xF0100010;
        Gui.drawRect(x - 3, y - 4, x + widest + 3, y - 3, fill);
        Gui.drawRect(x - 3, y + tall + 3, x + widest + 3, y + tall + 4, fill);
        Gui.drawRect(x - 3, y - 3, x + widest + 3, y + tall + 3, fill);
        Gui.drawRect(x - 4, y - 3, x - 3, y + tall + 3, fill);
        Gui.drawRect(x + widest + 3, y - 3, x + widest + 4, y + tall + 3, fill);
        int from = 0x505000FF;
        int to = (from & 0xFEFEFE) >> 1 | from & 0xFF000000;
        Gfx.fill(x - 3, y - 2, x - 2, y + tall + 2, from, to);
        Gfx.fill(x + widest + 2, y - 2, x + widest + 3, y + tall + 2, from, to);
        Gui.drawRect(x - 3, y - 3, x + widest + 3, y - 2, from);
        Gui.drawRect(x - 3, y + tall + 2, x + widest + 3, y + tall + 3, to);
        for (int i = 0; i < lines.size(); i++) {
            // GTNH greys every line after the first; a color written into the line wins.
            font.drawStringWithShadow(lines.get(i), x, y, i == 0 ? -1 : 0xFFAAAAAA);
            if (i == 0) y += 2;
            y += 10;
        }
        Gfx.pop();
    }

    public static boolean isShiftKeyDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    public static boolean isCtrlKeyDown() {
        //#if <=1.21.1
        return Screen.hasControlDown();
        //#else
        return Minecraft.getInstance().hasControlDown();
        //#endif
    }

    public static String getClipboardString() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    public static void setClipboardString(String text) {
        if (text != null && !text.isEmpty()) Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }

    // The game's side.

    @Override
    protected void init() {
        buttonList.clear();
        //#if >=26.1.2
        mc.onTextInputFocusChange(this, takesText());
        //#endif
        initGui();
    }

    @Override
    public void tick() {
        updateScreen();
    }

    @Override
    public void removed() {
        //#if >=26.1.2
        mc.onTextInputFocusChange(this, false);
        //#endif
        selectedButton = null;
        onGuiClosed();
    }

    @Override
    public boolean isPauseScreen() {
        return doesGuiPauseGame();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    //#if <=1.21.1
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        Gfx.begin(graphics);
        try {
            drawScreen(mouseX, mouseY, partialTicks);
        } finally {
            Gfx.end();
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        press(x, y, button);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        release(x, y, button);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dragX, double dragY) {
        drag(x, y, button);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        key(key, true);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scancode, int modifiers) {
        key(key, false);
        return true;
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        typed(typed);
        return true;
    }
    //#elif <=26.3
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        Gfx.begin(graphics);
        try {
            drawScreen(mouseX, mouseY, partialTicks);
        } finally {
            Gfx.end();
        }
    }

    /** The original draws its own backdrop, or none. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {}
    //#else
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Gfx.begin(graphics);
        try {
            drawScreen(graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
        } finally {
            Gfx.end();
        }
    }

    /** The original draws its own backdrop, or none. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {}
    //#endif

    //#if >=26.1.2

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        press(event.x(), event.y(), oldButton(event.button()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        release(event.x(), event.y(), oldButton(event.button()));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        drag(event.x(), event.y(), oldButton(event.button()));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        key(event.key(), true);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        key(event.key(), false);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        for (char typed : Character.toChars(event.codepoint())) {
            typed(typed);
        }
        return true;
    }
    //#endif

    /** 1.7.10's numbers: 0 left, 1 right, 2 middle. From 26.3 the game numbers them its windowing library's way. */
    //#if >=26.3
    private static int oldButton(int button) {
        return button == 1 ? 0 : button == 3 ? 1 : button == 2 ? 2 : button - 1;
    }
    //#elif >=26.1.2
    private static int oldButton(int button) {
        return button;
    }
    //#endif

    @Override
    public void mouseMoved(double x, double y) {
        mouseMovedOrUp((int) x, (int) y, -1);
    }

    //#if <=1.20.1
    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        wheel(x, y, amount);
        return true;
    }
    //#else
    @Override
    public boolean mouseScrolled(double x, double y, double amountX, double amountY) {
        // Shift turns a wheel sideways on some systems; the original only knows one axis.
        wheel(x, y, amountY != 0 ? amountY : amountX);
        return true;
    }
    //#endif

    private void event(double x, double y, int wheelDelta) {
        Mouse.setEvent(x, y, Mc.displayWidth() / (double) Math.max(1, width),
            Mc.displayHeight() / (double) Math.max(1, height), wheelDelta);
    }

    private void press(double x, double y, int button) {
        event(x, y, 0);
        pressedAt = System.currentTimeMillis();
        mouseClicked((int) x, (int) y, button);
    }

    private void release(double x, double y, int button) {
        event(x, y, 0);
        mouseMovedOrUp((int) x, (int) y, button);
    }

    private void drag(double x, double y, int button) {
        event(x, y, 0);
        mouseClickMove((int) x, (int) y, button, System.currentTimeMillis() - pressedAt);
    }

    private void wheel(double x, double y, double amount) {
        if (amount == 0) return;
        event(x, y, amount > 0 ? 120 : -120);
        handleMouseInput();
        event(x, y, 0);
    }

    private void key(int key, boolean down) {
        Keyboard.setEvent(key, (char) 0, down);
        handleKeyboardInput();
    }

    private void typed(char typed) {
        Keyboard.setEvent(Keyboard.KEY_NONE, typed, true);
        handleKeyboardInput();
    }
}
