package gtnhqol.radialmenu.mixin;

import gtnhqol.radialmenu.client.gui.GuiRadialWheel;
import gtnhqol.radialmenu.legacy.Mc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the crosshair while the wheel is open. The HUD draws it whether or not a screen is showing, in the middle of
 * the ring, right where the hovered entry's name goes. The rest of the HUD is deliberately left alone.
 */
//#if <=26.1.2
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(net.minecraft.client.gui.Hud.class)
//#endif
public abstract class CrosshairMixin {

    //#if <=1.21.1
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    //#endif
    private void radialmenu$notUnderTheWheel(CallbackInfo ci) {
        if (Mc.screen() instanceof GuiRadialWheel) {
            ci.cancel();
        }
    }
}
