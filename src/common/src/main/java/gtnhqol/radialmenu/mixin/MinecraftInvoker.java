package gtnhqol.radialmenu.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game only acts on its bindings with no screen up; under the wheel the mod asks it to. */
@Mixin(Minecraft.class)
public interface MinecraftInvoker {

    @Invoker("handleKeybinds")
    void radialmenu$handleKeybinds();
}
