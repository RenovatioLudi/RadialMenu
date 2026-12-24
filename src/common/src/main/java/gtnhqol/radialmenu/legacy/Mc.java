package gtnhqol.radialmenu.legacy;

import gtnhqol.radialmenu.mixin.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The few calls on the game client whose names differ between versions. */
public final class Mc {

    private Mc() {}

    public static Screen screen() {
        //#if <=26.1.2
        return Minecraft.getInstance().screen;
        //#else
        return Minecraft.getInstance().gui.screen();
        //#endif
    }

    public static void open(Screen screen) {
        //#if <=26.1.2
        Minecraft.getInstance().setScreen(screen);
        //#else
        Minecraft.getInstance().gui.setScreen(screen);
        //#endif
    }

    /**
     * Swaps the current screen without telling anyone: no release of bindings, no init, no mouse grab. Only for
     * hiding a screen for the length of one call.
     */
    public static void swapScreen(Screen screen) {
        //#if <=26.1.2
        Minecraft.getInstance().screen = screen;
        //#else
        try {
            if (screenField == null) {
                for (java.lang.reflect.Field field : net.minecraft.client.gui.Gui.class.getDeclaredFields()) {
                    if (field.getType() == Screen.class) {
                        field.setAccessible(true);
                        screenField = field;
                        break;
                    }
                }
            }
            screenField.set(Minecraft.getInstance().gui, screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        //#endif
    }

    //#if >=26.2
    private static java.lang.reflect.Field screenField;
    //#endif

    public static boolean isMouseGrabbed() {
        return Minecraft.getInstance().mouseHandler.isMouseGrabbed();
    }

    public static void setMouseGrabbed(boolean grabbed) {
        ((MouseHandlerAccessor) Minecraft.getInstance().mouseHandler).radialmenu$setGrabbed(grabbed);
    }

    public static long window() {
        //#if <=1.21.1
        return Minecraft.getInstance().getWindow().getWindow();
        //#else
        return Minecraft.getInstance().getWindow().handle();
        //#endif
    }

    /** The window in screen coordinates: what mouse positions are measured in. */
    public static int displayWidth() {
        return Minecraft.getInstance().getWindow().getScreenWidth();
    }

    public static int displayHeight() {
        return Minecraft.getInstance().getWindow().getScreenHeight();
    }

    /** A line in the player's own chat, seen by nobody else. */
    public static void chat(Component line) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        //#if <=1.21.1
        mc.gui.getChat().addMessage(line);
        //#elif <=26.1.2
        mc.gui.getChat().addClientSystemMessage(line);
        //#else
        mc.gui.hud.getChat().addClientSystemMessage(line);
        //#endif
    }

    /** A passing line above the hotbar. */
    public static void overlay(Component line) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        //#if <=1.21.1
        mc.player.displayClientMessage(line, true);
        //#else
        mc.player.sendOverlayMessage(line);
        //#endif
    }

    public static void chat(String line) {
        chat(Component.literal(line));
    }
}
