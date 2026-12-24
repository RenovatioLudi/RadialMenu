package gtnhqol.radialmenu.mixin;

import gtnhqol.radialmenu.client.input.InputPassthrough;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge and Forge ignore a game binding while any screen is up, which would stop the player dead while the wheel
 * is open.
 */
@Mixin(KeyMapping.class)
public abstract class KeyPassthroughMixin {

    @Shadow
    boolean isDown;

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void radialmenu$whileWheelIsUp(CallbackInfoReturnable<Boolean> cir) {
        if (isDown && InputPassthrough.isActive()) {
            cir.setReturnValue(true);
        }
    }
}
