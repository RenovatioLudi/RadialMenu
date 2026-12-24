package gtnhqol.radialmenu.legacy;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Key codes are the game's own, so what a screen receives compares equal to these. The last keyboard event is kept the
 * way the original's library keeps it: a key event carries a code, a typed character carries {@link #KEY_NONE}.
 */
public final class Keyboard {

    public static final int KEY_NONE = 0;
    public static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;
    public static final int KEY_RETURN = InputConstants.KEY_RETURN;
    public static final int KEY_NUMPADENTER = InputConstants.KEY_NUMPADENTER;
    public static final int KEY_TAB = InputConstants.KEY_TAB;
    public static final int KEY_BACK = InputConstants.KEY_BACKSPACE;
    public static final int KEY_DELETE = InputConstants.KEY_DELETE;
    public static final int KEY_LEFT = InputConstants.KEY_LEFT;
    public static final int KEY_RIGHT = InputConstants.KEY_RIGHT;
    public static final int KEY_UP = InputConstants.KEY_UP;
    public static final int KEY_DOWN = InputConstants.KEY_DOWN;
    public static final int KEY_HOME = InputConstants.KEY_HOME;
    public static final int KEY_END = InputConstants.KEY_END;
    public static final int KEY_PRIOR = InputConstants.KEY_PAGEUP;
    public static final int KEY_NEXT = InputConstants.KEY_PAGEDOWN;
    public static final int KEY_A = InputConstants.KEY_A;
    public static final int KEY_C = InputConstants.KEY_C;
    public static final int KEY_R = InputConstants.KEY_R;
    public static final int KEY_V = InputConstants.KEY_V;
    public static final int KEY_X = InputConstants.KEY_X;
    public static final int KEY_F15 = InputConstants.KEY_F15;
    public static final int KEY_LSHIFT = InputConstants.KEY_LSHIFT;
    public static final int KEY_RSHIFT = InputConstants.KEY_RSHIFT;
    public static final int KEY_LCONTROL = InputConstants.KEY_LCONTROL;
    public static final int KEY_RCONTROL = InputConstants.KEY_RCONTROL;
    public static final int KEY_LMENU = InputConstants.KEY_LALT;
    public static final int KEY_RMENU = InputConstants.KEY_RALT;

    private static int eventKey;
    private static char eventCharacter;
    private static boolean eventState;

    private Keyboard() {}

    public static boolean isKeyDown(int key) {
        if (key == KEY_NONE || key < 0) return false;
        //#if <=1.21.1
        return InputConstants.isKeyDown(Mc.window(), key);
        //#elif <=26.2
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
        //#else
        return InputConstants.isKeyDown(key);
        //#endif
    }

    static void setEvent(int key, char character, boolean state) {
        eventKey = key;
        eventCharacter = character;
        eventState = state;
    }

    public static int getEventKey() {
        return eventKey;
    }

    public static char getEventCharacter() {
        return eventCharacter;
    }

    public static boolean getEventKeyState() {
        return eventState;
    }

    /** The game repeats held keys in its screens already. */
    public static void enableRepeatEvents(boolean enable) {}
}
