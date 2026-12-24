package gtnhqol.radialmenu.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.radialmenu.client.input.KeyBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Says a key is down while an entry holds it, to everything that asks the keyboard rather than a key binding: Shift
 * and Control checks, a binding's own modifier, and the game re-reading its bindings when a screen closes.
 */
@Mixin(InputConstants.class)
public abstract class InputConstantsMixin {

    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    //#if <=1.21.1
    private static void radialmenu$injected(long window, int key, CallbackInfoReturnable<Boolean> cir) {
    //#elif <=26.2
    private static void radialmenu$injected(com.mojang.blaze3d.platform.Window window, int key,
        CallbackInfoReturnable<Boolean> cir) {
    //#else
    private static void radialmenu$injected(int key, CallbackInfoReturnable<Boolean> cir) {
    //#endif
        if (KeyBuffer.isDown(key)) {
            cir.setReturnValue(true);
        }
    }
}
