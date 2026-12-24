package gtnhqol.radialmenu.mixin;

import gtnhqol.radialmenu.client.input.InputPassthrough;
import net.minecraft.client.KeyboardHandler;
//#if >1.21.1
import net.minecraft.client.input.KeyEvent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.7.10 goes on reading keys under a screen that asks for it. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    @Inject(method = "keyPress", at = @At("HEAD"))
    //#if <=1.21.1
    private void radialmenu$underTheWheel(long window, int key, int scancode, int action, int modifiers,
        CallbackInfo ci) {
        InputPassthrough.key(window, key, scancode, action);
    }
    //#else
    private void radialmenu$underTheWheel(long window, int action, KeyEvent event, CallbackInfo ci) {
        InputPassthrough.key(window, action, event);
    }
    //#endif
}
