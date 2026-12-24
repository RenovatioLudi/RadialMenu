package gtnhqol.radialmenu.client.input;

import net.minecraft.client.KeyMapping;

/**
 * Restores the press state of keys the player is physically holding when the wheel opens.
 *
 * <p>
 * Opening any screen releases every binding, and the game only updates them again from input events. A key that is
 * already down produces no new one - so a player who opens the wheel while running would simply stop running.
 *
 * <p>
 * Re-applying the physical state once, right after the screen opens, fixes that. It has to happen after the screen is
 * set, not before, or the release will undo it. Only bound keys have a physical state to read, which is fine because
 * the player cannot be holding the others.
 */
public final class HeldKeyResync {

    private HeldKeyResync() {}

    /** Re-presses every binding whose physical key or mouse button is currently down. */
    public static void resyncHeldKeys() {
        for (KeyMapping binding : KeyBindingLookup.all()) {
            if (KeyInjector.isPhysicallyDown(binding)) {
                // Only the binding: the keyboard already says the key is down, and will say when it is not.
                KeyInjector.mark(binding);
            }
        }
    }
}
