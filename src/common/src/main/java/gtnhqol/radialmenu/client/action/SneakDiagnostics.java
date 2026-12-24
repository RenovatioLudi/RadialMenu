package gtnhqol.radialmenu.client.action;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.input.KeyBindingLookup;
import gtnhqol.radialmenu.client.input.KeyInjector;
import gtnhqol.radialmenu.config.RadialMenuConfig;
import gtnhqol.radialmenu.legacy.Keyboard;
import gtnhqol.radialmenu.legacy.Mc;

/**
 * Prints what the game actually believes at the moment of an injected press: the keyboard's answer, the binding's
 * answer, and what a mod reading "is the player sneaking" would get - so one line says which link is broken.
 *
 * <p>
 * Off unless {@code logKeyState} is switched on in the config, because this runs on every press.
 */
public final class SneakDiagnostics {

    private SneakDiagnostics() {}

    public static void log(String what, KeyMapping binding) {
        if (!RadialMenuConfig.logKeyState) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        KeyMapping sneak = mc.options.keyShift;

        StringBuilder line = new StringBuilder("key state [").append(what)
            .append("] binding=")
            .append(binding == null ? "none" : binding.getName())
            .append("/key=")
            .append(binding == null ? "none" : KeyInjector.keyOf(binding).getName())
            .append("/pressed=")
            .append(binding != null && binding.isDown())
            // The field itself, beside what isDown() answers, which a loader masks by context and modifier.
            .append("/raw=")
            .append(binding != null && KeyInjector.isHeld(binding));
        line.append(" sneakKey=")
            .append(KeyInjector.keyOf(sneak).getName())
            .append("/pressed=")
            .append(sneak.isDown())
            .append("/raw=")
            .append(KeyInjector.isHeld(sneak))
            .append("/same=")
            .append(binding == sneak);

        // How many bindings answer to the same description. Two would mean the picker cannot tell them apart and the
        // one being pressed is not the one the game reads - which looks exactly like a press that does nothing.
        int sameDescription = 0;
        for (KeyMapping candidate : KeyBindingLookup.all()) {
            if (sneak.getName()
                .equals(candidate.getName())) {
                sameDescription++;
            }
        }
        line.append(" sneakBindings=")
            .append(sameDescription);
        line.append(" lshift=")
            .append(Keyboard.isKeyDown(Keyboard.KEY_LSHIFT))
            .append("/rshift=")
            .append(Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
        line.append(" focus=")
            .append(Mc.isMouseGrabbed())
            .append("/screen=")
            .append(
                Mc.screen() == null ? "none"
                    : Mc.screen()
                        .getClass()
                        .getSimpleName());

        if (player == null) {
            line.append(" player=none");
        } else {
            line.append(" isShiftKeyDown=")
                .append(player.isShiftKeyDown())
                .append(" isCrouching=")
                .append(player.isCrouching());
        }

        RadialMenu.LOGGER.info(line.toString());
    }
}
