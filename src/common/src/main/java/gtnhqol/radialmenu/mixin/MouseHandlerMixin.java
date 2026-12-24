package gtnhqol.radialmenu.mixin;

import gtnhqol.radialmenu.client.input.InputPassthrough;
import net.minecraft.client.MouseHandler;
//#if >1.21.1
import net.minecraft.client.input.MouseButtonInfo;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as for keys: a binding on a mouse button keeps working under the wheel. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    //#if <=1.21.1
    @Inject(method = "onPress", at = @At("HEAD"))
    private void radialmenu$underTheWheel(long window, int button, int action, int modifiers, CallbackInfo ci) {
        InputPassthrough.button(window, button, action);
    }
    //#else
    @Inject(method = "onButton", at = @At("HEAD"))
    private void radialmenu$underTheWheel(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        InputPassthrough.button(window, button.button(), action);
    }
    //#endif
}
