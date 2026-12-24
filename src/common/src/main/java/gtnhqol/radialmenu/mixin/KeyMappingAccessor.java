package gtnhqol.radialmenu.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The state a key press would write, for a binding that may have no key to press. */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {

    @Accessor("isDown")
    boolean radialmenu$isPressed();

    @Accessor("isDown")
    void radialmenu$setPressed(boolean pressed);

    @Accessor("clickCount")
    int radialmenu$getPressTime();

    @Accessor("clickCount")
    void radialmenu$setPressTime(int count);

    @Accessor("key")
    InputConstants.Key radialmenu$getKey();

    @Accessor("key")
    void radialmenu$setKey(InputConstants.Key key);
}
