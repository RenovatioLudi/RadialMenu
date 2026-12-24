package gtnhqol.radialmenu.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
//#if >1.21.1
import net.minecraft.client.input.KeyEvent;
//#endif

import gtnhqol.radialmenu.legacy.GuiScreen;
import gtnhqol.radialmenu.legacy.Mc;
import gtnhqol.radialmenu.mixin.MinecraftInvoker;

/**
 * 1.7.10 keeps reading the keyboard and mouse into its key bindings, and acting on them, while the screen in front
 * says {@code allowUserInput}. Later versions have no such switch, so this does the same for the wheel: the player
 * walks, jumps and uses their keys while it is open.
 */
public final class InputPassthrough {

    private InputPassthrough() {}

    public static boolean isActive() {
        Screen screen = Mc.screen();
        return screen instanceof GuiScreen && ((GuiScreen) screen).allowUserInput;
    }

    //#if <=1.21.1
    public static void key(long window, int key, int scancode, int action) {
        if (window == Mc.window()) {
            feed(InputConstants.getKey(key, scancode), action);
        }
    }
    //#else
    public static void key(long window, int action, KeyEvent event) {
        if (window == Mc.window()) {
            feed(InputConstants.getKey(event), action);
        }
    }
    //#endif

    public static void button(long window, int button, int action) {
        if (window == Mc.window()) {
            feed(InputConstants.Type.MOUSE.getOrCreate(button), action);
        }
    }

    /** {@code action} is the game's: 0 for a release, 1 for a press, anything else a repeat. */
    private static void feed(InputConstants.Key key, int action) {
        if (!isActive()) {
            return;
        }
        KeyMapping.set(key, action != 0);
        if (action == 1) {
            KeyMapping.click(key);
        }
    }

    /** Once a tick, what the game would have done with those bindings had no screen been open. */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && isActive()) {
            ((MinecraftInvoker) mc).radialmenu$handleKeybinds();
        }
    }
}
