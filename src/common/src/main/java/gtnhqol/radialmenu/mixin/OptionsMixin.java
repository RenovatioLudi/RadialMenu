package gtnhqol.radialmenu.mixin;

import net.minecraft.client.Options;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import gtnhqol.radialmenu.client.input.KeyInjector;

/** A key lent to an unbound binding for the length of a press must not be saved as the player's choice. */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @Inject(method = "save", at = @At("HEAD"))
    private void radialmenu$withoutLentKeys(CallbackInfo ci) {
        KeyInjector.showLentKeys(false);
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void radialmenu$withLentKeys(CallbackInfo ci) {
        KeyInjector.showLentKeys(true);
    }
}
