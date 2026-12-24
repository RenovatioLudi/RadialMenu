package gtnhqol.radialmenu.client.input;

import java.util.HashSet;
import java.util.Set;

import gtnhqol.radialmenu.legacy.Keyboard;

/**
 * Keeps a key that was already down when a screen opened from typing into it.
 *
 * <p>
 * The case that needed it: a script's prompt opens while the wheel key is still held, and the key auto-repeats into the
 * text box until it is let go. The character does not ride on the key event: the game sends the key, then a text event
 * of its own with no key code, which no check on the key code can recognise. That text event always directly follows
 * the key event it came from, so the one after a swallowed key is swallowed with it.
 *
 * <p>
 * Only keys that produce events are affected. A key held down by {@link KeyBuffer} for an injected press never
 * produces one, so it cannot block the player from typing while that press lasts.
 */
public final class KeysHeldOnOpen {

    private final Set<Integer> held = new HashSet<>();

    private boolean swallowNextText;

    /** Notes every key down at this moment. Call when the screen is created, before it receives any input. */
    public KeysHeldOnOpen() {
        for (int key = FIRST_KEY; key <= LAST_KEY; key++) {
            if (Keyboard.isKeyDown(key)) {
                held.add(key);
            }
        }
    }

    //#if <=26.2
    private static final int FIRST_KEY = 32;
    private static final int LAST_KEY = 348;
    //#else
    private static final int FIRST_KEY = 4;
    private static final int LAST_KEY = 290;
    //#endif

    /**
     * Whether the keyboard event being handled belongs to a key held since the screen opened, and should be ignored.
     *
     * <p>
     * A key stops counting once it is seen up - by its own release event, or by being up when any other event
     * arrives, which covers a release this screen never received. A press is not taken as proof of a release: the
     * press that opened the screen can still be in the queue the first time the screen reads it.
     */
    public boolean swallow() {
        int key = Keyboard.getEventKey();
        if (key == Keyboard.KEY_NONE) {
            boolean text = swallowNextText;
            swallowNextText = false;
            return text;
        }
        swallowNextText = false;

        held.removeIf(other -> other != key && !Keyboard.isKeyDown(other));
        if (!held.contains(key)) {
            return false;
        }
        if (!Keyboard.getEventKeyState()) {
            held.remove(key);
            return true;
        }
        swallowNextText = true;
        return true;
    }
}
