package gtnhqol.radialmenu;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.IntConsumer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import gtnhqol.radialmenu.core.action.Modifiers;

/** The few things only a mod loader can do. Each loader's entry point fills these in. */
public final class Platform {

    /** Posts the loader's key input event for a key that nobody pressed. */
    public static IntConsumer keyEvent = key -> {};

    /** The modifier a binding wants held with its key, which only NeoForge and Forge bindings have. */
    public static Function<KeyMapping, Modifiers> modifierOf = binding -> Modifiers.NONE;

    /** Whether the modifier a binding was given is down, as the loader counts it: Ctrl means Command on a Mac. */
    public static Predicate<KeyMapping> modifierDown = binding -> true;

    private Platform() {}

    /** A key of the keyboard as a binding holds it. */
    public static InputConstants.Key keyboardKey(int code) {
        //#if <=26.2
        return InputConstants.Type.KEYSYM.getOrCreate(code);
        //#else
        return InputConstants.Type.KEYBOARD.getOrCreate(code);
        //#endif
    }
}
