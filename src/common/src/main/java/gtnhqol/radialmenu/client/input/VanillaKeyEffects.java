package gtnhqol.radialmenu.client.input;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;

import gtnhqol.radialmenu.legacy.Mc;

/**
 * Handles the vanilla bindings that writing press state cannot reach.
 *
 * <p>
 * Nearly every binding is read once a tick, so a synthetic press works on it. The screenshot and full screen keys are
 * matched against the key event itself, so vanilla only acts on them when a real one arrives. Rather than let those two
 * silently do nothing, their effect is applied directly, and no uncounted press is left behind.
 */
public final class VanillaKeyEffects {

    private VanillaKeyEffects() {}

    /**
     * Applies the effect if this is one of the unreachable bindings.
     *
     * @return true if handled, meaning the caller must not inject a press
     */
    public static boolean tryRun(KeyMapping binding) {
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;
        if (options == null || binding == null) {
            return false;
        }

        if (binding == options.keyScreenshot) {
            //#if <=26.1.2
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), line -> mc.execute(() -> Mc.chat(line)));
            //#else
            Screenshot.grab(mc, false);
            //#endif
            return true;
        }

        if (binding == options.keyFullscreen) {
            //#if <=26.2
            mc.getWindow().toggleFullScreen();
            options.fullscreen().set(mc.getWindow().isFullscreen());
            //#else
            options.fullscreen().set(!options.fullscreen().get());
            //#endif
            options.save();
            return true;
        }

        return false;
    }
}
