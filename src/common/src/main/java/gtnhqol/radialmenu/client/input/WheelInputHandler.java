package gtnhqol.radialmenu.client.input;

import gtnhqol.radialmenu.Platform;

import gtnhqol.radialmenu.legacy.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import gtnhqol.radialmenu.client.action.ActionExecutors;
import gtnhqol.radialmenu.client.action.WithoutScreen;
import gtnhqol.radialmenu.client.gui.GuiRadialWheel;
import gtnhqol.radialmenu.client.gui.GuiStack;
import gtnhqol.radialmenu.client.gui.editor.GuiProfileManager;
import gtnhqol.radialmenu.client.profile.ProfileManager;
import gtnhqol.radialmenu.client.script.ScriptHost;

/**
 * Opens and closes the wheel, and drives the per-tick bookkeeping.
 *
 * <p>
 * The open key is polled from hardware rather than read through {@code consumeClick()}, because hold-to-open needs
 * to know the key is still down, and {@code consumeClick()} consumes the press instead of reporting a state. Polling also
 * keeps working while the wheel screen is up.
 */
public class WheelInputHandler {


    private boolean wheelKeyDown;

    /** Auto-binding runs once per world, on the first tick where a player exists. */
    private boolean autoBindApplied;

    /**
     * Run at the start of each client tick, after every other mod's handler and after {@link WithoutScreen#endTick},
     * so the screen is its real self again by the time this opens or closes the wheel.
     */
    public void onClientTick() {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null || mc.player == null) {
            // Leaving a world strands anything an entry was holding down, since no physical key will release it.
            if (wheelKeyDown) {
                wheelKeyDown = false;
            }
            autoBindApplied = false;
            KeybindStateTracker.releaseAll();
            // Lines and chain steps still waiting were meant for where they were started.
            ActionExecutors.cancelAll();
            // A script waiting for a chat line it will never get now, on a server it is no longer talking to.
            if (ScriptHost.hasRunning()) {
                ScriptHost.cancelAll("left the world");
            }
            return;
        }

        if (!autoBindApplied) {
            autoBindApplied = true;
            applyAutoBind(mc);
        }

        KeybindStateTracker.onClientTick();
        if (ActionExecutors.runPending() && WithoutScreen.wheelIsUp()) {
            // A mod reading its keys from a tick handler would find a screen open and skip the press. NEI reads at
            // the start of the tick, before this, so the wheel has to be hidden on the tick after the press - which
            // is fine, because consumeClick() is a counter that waits until something takes it.
            WithoutScreen.armNextTick();
        }
        // After runPending, and that order is load-bearing: a choice made last tick is applied by the resume executor
        // in the queue above, so by the time the host looks, a wheel that closed because of it is not read as a wheel
        // the player dismissed.
        ScriptHost.onClientTick();

        GuiStack.openRequested();

        if (WheelKeyBindings.nextProfile.consumeClick()) {
            ProfileManager.cycle(1);
        }
        if (WheelKeyBindings.previousProfile.consumeClick()) {
            ProfileManager.cycle(-1);
        }
        if (WheelKeyBindings.openEditor.consumeClick()) {
            // Deferred by a tick, like the chat command: opening a screen from here would be undone by whatever
            // closes right after the key is handled.
            GuiStack.requestOpen(new GuiProfileManager());
        }

        // The modifier only has to be there to open the wheel; letting go of it first does not close it.
        boolean down = KeyInjector.isPhysicallyDown(WheelKeyBindings.openWheel)
            && (wheelKeyDown || Platform.modifierDown.test(WheelKeyBindings.openWheel));
        if (down != wheelKeyDown) {
            wheelKeyDown = down;
            if (down) {
                openWheel(mc);
            } else {
                releaseWheel(mc);
            }
        }
    }

    /**
     * The first thing and the last thing done in a tick phase, around every other mod's handler: hides the wheel from
     * mods that will not act while a screen is open.
     */
    public static void beginTickPhase() {
        WithoutScreen.beginTick();
    }

    public static void endTickPhase(boolean startPhase) {
        WithoutScreen.endTick(startPhase);
    }

    /**
     * Picks the profile bound to the world that was just joined.
     *
     * <p>
     * Read on the first tick rather than from a connection event, because the server data and the integrated server's
     * folder name are not both reliably in place until the client is actually in the world.
     */
    private void applyAutoBind(Minecraft mc) {
        String serverAddress = null;
        String worldName = null;

        if (mc.hasSingleplayerServer()) {
            worldName = worldFolder(mc);
        } else {
            ServerData data = mc.getCurrentServer();
            if (data != null) {
                serverAddress = data.ip;
            }
        }

        ProfileManager.applyAutoBind(serverAddress, worldName);
    }

    /** The running world's folder, as the original has it: two worlds may share a name, never a folder. */
    public static String worldFolder(Minecraft mc) {
        return mc.getSingleplayerServer()
            .getWorldPath(LevelResource.ROOT)
            .toAbsolutePath()
            .normalize()
            .getFileName()
            .toString();
    }

    private void openWheel(Minecraft mc) {
        // Refuse to open on top of someone else's GUI - the wheel would steal a screen the player is using.
        if (Mc.screen() != null) {
            return;
        }
        Mc.open(new GuiRadialWheel());
    }

    private void releaseWheel(Minecraft mc) {
        if (Mc.screen() instanceof GuiRadialWheel) {
            ((GuiRadialWheel) Mc.screen()).onWheelKeyReleased();
        }
    }
}
