package gtnhqol.radialmenu.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether the game holds the mouse, which some mods ask before they act on a key. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    @Accessor("mouseGrabbed")
    void radialmenu$setGrabbed(boolean grabbed);
}
