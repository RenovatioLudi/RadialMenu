package gtnhqol.radialmenu.client.input;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import gtnhqol.radialmenu.Platform;
import gtnhqol.radialmenu.config.RadialMenuConfig;
import gtnhqol.radialmenu.core.action.Modifiers;
import gtnhqol.radialmenu.legacy.Keyboard;
import gtnhqol.radialmenu.legacy.Mouse;
import gtnhqol.radialmenu.mixin.KeyMappingAccessor;

/**
 * Makes a {@link KeyMapping} look pressed even when no physical key is bound to it.
 *
 * <p>
 * The game's own entry points look a binding up by its key, which an unbound binding does not have, so the two fields
 * a real press would write are written directly:
 * <ul>
 * <li>{@code isDown} backs {@code isDown()} - "is it held right now", used for movement and hold-style actions.</li>
 * <li>{@code clickCount} backs {@code consumeClick()}, which returns true once per counted press.</li>
 * </ul>
 *
 * <p>
 * Some mods read those from a key input event handler, so bumping the counter is not enough on its own - the event
 * has to be posted too, or the handler never runs.
 */
public final class KeyInjector {

    /**
     * Key lent to an unbound binding while an action holds it down: F15, which no keyboard in use has, so nothing can
     * press it by accident and nothing the player has bound can collide with it.
     */
    private static final int LENT_KEY_CODE = Keyboard.KEY_F15;

    /** Bindings currently carrying the lent key, by identity - two bindings can compare equal and must not share. */
    private static final Set<KeyMapping> LENT = Collections.newSetFromMap(new IdentityHashMap<>());

    private static final Map<KeyMapping, Integer> WRITTEN = new IdentityHashMap<>();

    /** The modifiers written for each held binding, which may no longer be the ones it has. */
    private static final Map<KeyMapping, Modifiers> OWN = new IdentityHashMap<>();

    private KeyInjector() {}

    /**
     * Lends a key to a binding that has none, for as long as the press lasts. Some mods never look past the key and
     * ignore a binding without one, however correctly it is pressed.
     */
    private static void lendKeyCode(KeyMapping binding) {
        if (RadialMenuConfig.lendKeyCodeToUnbound && binding.isUnbound() && LENT.add(binding)) {
            access(binding).radialmenu$setKey(Platform.keyboardKey(LENT_KEY_CODE));
        }
    }

    /** Gives the key back, so the binding reads as unbound again everywhere the player might look at it. */
    private static void returnKeyCode(KeyMapping binding) {
        // A player who gave the binding a key while it was held keeps that key.
        if (LENT.remove(binding) && keyOf(binding).equals(Platform.keyboardKey(LENT_KEY_CODE))) {
            access(binding).radialmenu$setKey(InputConstants.UNKNOWN);
        }
    }

    /** Takes the lent keys off for the time it takes to save the options, or puts them back on. */
    public static void showLentKeys(boolean shown) {
        InputConstants.Key lent = Platform.keyboardKey(LENT_KEY_CODE);
        for (KeyMapping binding : LENT) {
            if (keyOf(binding).equals(shown ? InputConstants.UNKNOWN : lent)) {
                access(binding).radialmenu$setKey(shown ? lent : InputConstants.UNKNOWN);
            }
        }
    }

    private static KeyMappingAccessor access(KeyMapping binding) {
        return (KeyMappingAccessor) binding;
    }

    /** The key the binding is on, {@link InputConstants#UNKNOWN} for none. */
    public static InputConstants.Key keyOf(KeyMapping binding) {
        return access(binding).radialmenu$getKey();
    }

    private static boolean onKeyboard(InputConstants.Key key) {
        //#if <=26.2
        return key.getType() == InputConstants.Type.KEYSYM && key.getValue() > 0;
        //#else
        return key.getType() == InputConstants.Type.KEYBOARD && key.getValue() > 0;
        //#endif
    }

    /**
     * Marks the binding as held and counts one press, as a real key does: once per press, not every tick, or a mod's
     * toggle would be left flickering.
     */
    public static void press(KeyMapping binding) {
        lendKeyCode(binding);
        KeyMappingAccessor accessor = access(binding);
        accessor.radialmenu$setPressed(true);
        accessor.radialmenu$setPressTime(accessor.radialmenu$getPressTime() + 1);
        holdKeys(binding);
    }

    /** Marks the binding as held without counting a press - for keeping a toggle or hold down. */
    public static void hold(KeyMapping binding) {
        access(binding).radialmenu$setPressed(true);
        holdKeys(binding);
    }

    /** The binding reads as held, and nothing else: for a key the player really is holding. */
    static void mark(KeyMapping binding) {
        access(binding).radialmenu$setPressed(true);
    }

    /** Says the binding's key is down, and the modifier it needs, to everything that asks the keyboard. */
    private static void holdKeys(KeyMapping binding) {
        InputConstants.Key key = keyOf(binding);
        if (onKeyboard(key)) {
            Integer before = WRITTEN.put(binding, key.getValue());
            if (before != null && before != key.getValue()) {
                KeyBuffer.set(before, false);
            }
            KeyBuffer.set(key.getValue(), true);
        }
        Modifiers own = Platform.modifierOf.apply(binding);
        Modifiers before = OWN.put(binding, own);
        if (before != null) {
            // Only what it no longer asks for: the rest stays down without a gap.
            ModifierKeys.release(
                Modifiers.of(before.shift && !own.shift, before.ctrl && !own.ctrl, before.alt && !own.alt));
        }
        ModifierKeys.hold(own);
    }

    /** Clears both fields, exactly as the game's own release does. */
    public static void release(KeyMapping binding) {
        KeyMappingAccessor accessor = access(binding);
        accessor.radialmenu$setPressed(false);
        accessor.radialmenu$setPressTime(0);
        InputConstants.Key key = keyOf(binding);
        if (onKeyboard(key)) {
            KeyBuffer.set(key.getValue(), false);
        }
        // The key it was on when it was pressed, if the player has rebound it since.
        Integer written = WRITTEN.remove(binding);
        if (written != null) {
            KeyBuffer.set(written, false);
        }
        ModifierKeys.release(OWN.remove(binding));
        returnKeyCode(binding);
    }

    public static boolean isHeld(KeyMapping binding) {
        return access(binding).radialmenu$isPressed();
    }

    /**
     * Posts a key input event so handlers that only run on input see the press. Must be called with the radial screen
     * already out of the way: handlers both check for a screen and open their own.
     */
    public static void fireInputEvent(KeyMapping binding) {
        InputConstants.Key key = keyOf(binding);
        if (onKeyboard(key)) {
            Platform.keyEvent.accept(key.getValue());
        }
    }

    /** Whether the physical key or mouse button behind a binding is down right now. */
    public static boolean isPhysicallyDown(KeyMapping binding) {
        InputConstants.Key key = keyOf(binding);
        if (key.equals(InputConstants.UNKNOWN)) {
            return false;
        }
        if (key.getType() == InputConstants.Type.MOUSE) {
            return Mouse.isButtonDown(key.getValue());
        }
        return onKeyboard(key) && Keyboard.isKeyDown(key.getValue());
    }
}
