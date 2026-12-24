package gtnhqol.radialmenu.client.gui;

import gtnhqol.radialmenu.legacy.Mc;
import java.util.ArrayDeque;
import java.util.Deque;

import gtnhqol.radialmenu.legacy.GuiScreen;

/**
 * Back-navigation for the editor screens.
 *
 * <p>
 * A screen has no notion of a parent, so without this every editor screen would have to know which
 * screen opened it. Pushing instead means a picker can be opened from anywhere and still return to the right place.
 */
public final class GuiStack {

    private static final Deque<GuiScreen> STACK = new ArrayDeque<>();

    private GuiStack() {}

    /** Opens a screen, remembering the current one to come back to. */
    public static void push(GuiScreen screen) {
        if (Mc.screen() instanceof GuiScreen) {
            STACK.push((GuiScreen) Mc.screen());
        }
        Mc.open(screen);
    }

    /** Returns to the screen that opened the current one, or closes if there is none. */
    public static void pop() {
        Mc.open(STACK.isEmpty() ? null : STACK.pop());
    }

    /** Closes the whole editor, discarding the trail. */
    public static void closeAll() {
        STACK.clear();
        Mc.open(null);
    }

    public static boolean hasParent() {
        return !STACK.isEmpty();
    }

    private static GuiScreen requested;

    /**
     * Asks for a screen to be opened on the next client tick.
     *
     * <p>
     * Needed by the chat command: opening a screen from inside command handling fights with the chat screen closing
     * right afterwards, which would leave the requested screen immediately replaced by null.
     */
    public static void requestOpen(GuiScreen screen) {
        requested = screen;
    }

    /** Called once per client tick; opens whatever was requested. */
    public static void openRequested() {
        if (requested == null) {
            return;
        }
        GuiScreen screen = requested;
        requested = null;
        STACK.clear();
        Mc.open(screen);
    }
}
