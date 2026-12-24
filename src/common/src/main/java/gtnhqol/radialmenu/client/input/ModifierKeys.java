package gtnhqol.radialmenu.client.input;

import gtnhqol.radialmenu.legacy.Keyboard;

import gtnhqol.radialmenu.core.action.Modifiers;

/**
 * Holds Shift, Ctrl or Alt down for a mod that reads them from the keyboard rather than from a keybinding.
 *
 * <p>
 * The keybind injection cannot reach that case at all. a Shift check asks the keyboard about both Shift keys and nothing else - no binding is consulted, so no binding
 * can
 * be pressed to say yes. {@link KeyBuffer} is where the answer actually lives, and the left-hand key of each pair is
 * the
 * one written: a modifier has two codes and holding either satisfies every check in the game.
 */
public final class ModifierKeys {

    private ModifierKeys() {}

    /** Writes the wanted modifiers into the key buffer. Call once per tick while they should be held. */
    public static void hold(Modifiers modifiers) {
        if (modifiers == null || !modifiers.any()) {
            return;
        }
        if (modifiers.shift) {
            KeyBuffer.set(Keyboard.KEY_LSHIFT, true);
        }
        if (modifiers.ctrl) {
            KeyBuffer.set(Keyboard.KEY_LCONTROL, true);
        }
        if (modifiers.alt) {
            KeyBuffer.set(Keyboard.KEY_LMENU, true);
        }
    }

    /** Clears what {@link #hold} wrote. A modifier the player is really holding still reads as held. */
    public static void release(Modifiers modifiers) {
        if (modifiers == null || !modifiers.any()) {
            return;
        }
        if (modifiers.shift) {
            KeyBuffer.set(Keyboard.KEY_LSHIFT, false);
        }
        if (modifiers.ctrl) {
            KeyBuffer.set(Keyboard.KEY_LCONTROL, false);
        }
        if (modifiers.alt) {
            KeyBuffer.set(Keyboard.KEY_LMENU, false);
        }
    }
}
