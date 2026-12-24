package gtnhqol.radialmenu.client.action;

import net.minecraft.client.gui.screens.Screen;

import gtnhqol.radialmenu.legacy.Mc;

import gtnhqol.radialmenu.client.gui.GuiRadialWheel;
import gtnhqol.radialmenu.core.action.ActionSpec;

/**
 * Hides the wheel from mods that refuse to act while a screen is open.
 *
 * <p>
 * Everything the wheel fires normally runs with the wheel already closed, because a receiver may well check: NEI
 * returns while a screen is open, and another asks whether the game holds the mouse. An entry marked {@code keepOpen} has no such moment - the whole
 * point is that the wheel stays - so those entries did nothing, with nothing in the log to say why. The injection had
 * genuinely succeeded; the receiver declined.
 *
 * <p>
 * Two moments are covered, because a mod can read a key in two places:
 * <ul>
 * <li>Inside the key input event posted during the injection - {@link #runAction}.</li>
 * <li>In its own client tick handler, which is where NEI reads - {@link #beginTick} and {@link #endTick},
 * wrapped around the tick after a press was made.</li>
 * </ul>
 *
 * <p>
 * The wheel's tick handlers run before and after the ordinary ones where the loader can order them.
 *
 * <p>
 * The fields are written directly rather than by opening and closing screens, which would release every binding,
 * set the screen up again, and grab and release the mouse - re-centring the cursor, which on this screen is the
 * player's aim. Nothing renders inside a tick phase, so no frame ever sees the substitution.
 *
 * <p>
 * <b>The restore is conditional, and that is the whole trick.</b> A handler may open a GUI of its own -
 * AdventureBackpack2 opens the backpack - and putting the wheel back unconditionally would clobber it, which is
 * exactly the bug that made "close before injecting" the rule everywhere else. Restoring only when the screen is
 * still clear leaves that case alone: the mod's GUI stays up and the wheel is gone, which is what the player asked
 * for.
 */
public final class WithoutScreen {

    private WithoutScreen() {}

    /**
     * Set when a press was made while the wheel was up, so the next tick runs with the wheel hidden.
     *
     * <p>
     * The next tick, not this one: a press made in the mod's own listener has already missed the readers that ran
     * earlier in the same phase, and {@code isPressed()} is a counter that survives until something takes it.
     */
    private static boolean armed;

    private static Screen hiddenScreen;
    private static boolean hiddenFocus;

    /**
     * Whether the screen in the way is the wheel's own.
     *
     * <p>
     * Deliberately only the wheel. Any other screen - a chest, the chat box - is the player's doing and none of this
     * mod's business to lie about; an action firing while one of those is open should see the world as it is.
     */
    public static boolean wheelIsUp() {
        return Mc.screen() instanceof GuiRadialWheel;
    }

    public static void runAction(ActionSpec spec) {
        Screen screen = Mc.screen();
        boolean hadFocus = Mc.isMouseGrabbed();

        Mc.swapScreen(null);
        Mc.setMouseGrabbed(true);
        try {
            // Straight to the execution: going back through runNow would find the screen already cleared and simply
            // call this again.
            ActionExecutors.execute(spec);
        } finally {
            if (Mc.screen() == null) {
                Mc.swapScreen(screen);
                Mc.setMouseGrabbed(hadFocus);
            }
        }
    }

    /** Asks for the next tick to run with the wheel hidden. */
    public static void armNextTick() {
        armed = true;
    }

    /** Called at the start of a tick phase, before any ordinary handler. */
    public static void beginTick() {
        if (!armed || hiddenScreen != null) {
            return;
        }
        if (!(Mc.screen() instanceof GuiRadialWheel)) {
            armed = false;
            return;
        }
        hiddenScreen = Mc.screen();
        hiddenFocus = Mc.isMouseGrabbed();
        Mc.swapScreen(null);
        Mc.setMouseGrabbed(true);
    }

    /**
     * Called after every ordinary handler has had its turn.
     *
     * @param startPhase whether this was phase START, which is the one that has to happen before the arming is
     *                   spent - the END phase of the same tick comes first, and clearing it there would leave the
     *                   wheel in plain sight for the reader that actually matters
     */
    public static void endTick(boolean startPhase) {
        if (hiddenScreen == null) {
            return;
        }
        if (startPhase) {
            armed = false;
        }
        if (Mc.screen() == null) {
            Mc.swapScreen(hiddenScreen);
            Mc.setMouseGrabbed(hiddenFocus);
        }
        hiddenScreen = null;
    }
}
