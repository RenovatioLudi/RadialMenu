package gtnhqol.radialmenu.client.input;

import java.util.HashSet;
import java.util.Set;

/**
 * The keys an entry is holding down that nobody is pressing.
 *
 * <p>
 * Some readers never consult a key binding: a Shift check asks the keyboard, a binding with a modifier asks for that
 * modifier, and the game re-reads every binding from the keyboard when a screen closes. An injected press that the
 * keyboard does not report is invisible to all three, so {@code InputConstants.isKeyDown} answers yes for whatever is
 * in here. Unlike the original's buffer, nothing clears it between frames: every key put in has to be taken out.
 */
public final class KeyBuffer {

    private static final Set<Integer> DOWN = new HashSet<>();

    private KeyBuffer() {}

    public static void set(int keyCode, boolean down) {
        if (keyCode <= 0) {
            return;
        }
        if (down) {
            DOWN.add(keyCode);
        } else {
            DOWN.remove(keyCode);
        }
    }

    public static boolean isDown(int keyCode) {
        return !DOWN.isEmpty() && DOWN.contains(keyCode);
    }

    public static void clear() {
        DOWN.clear();
    }
}
