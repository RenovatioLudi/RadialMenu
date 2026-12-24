package gtnhqol.radialmenu.client.input;

import java.util.Arrays;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
//#if >1.21.1
import net.minecraft.resources.Identifier;
//#endif

import gtnhqol.radialmenu.RadialMenu;

/**
 * The mod's own keybindings.
 *
 * <p>
 * Two physical keys is the whole budget - the point of the mod is to stop spending them, so everything else is reached
 * through the wheel or the {@code /radialmenu} command. Each loader registers what {@link #create} returns.
 */
public final class WheelKeyBindings {

    //#if <=1.21.1
    public static final String CATEGORY = "key.categories." + RadialMenu.MODID;
    //#else
    public static final KeyMapping.Category CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath(RadialMenu.MODID, "main"));
    //#endif

    public static KeyMapping openWheel;

    /** Next profile in the sorted list. */
    public static KeyMapping nextProfile;

    /** Previous profile, for stepping back without cycling all the way round. */
    public static KeyMapping previousProfile;

    /** Opens the profile editor without going through the wheel or the chat command. */
    public static KeyMapping openEditor;

    private WheelKeyBindings() {}

    public static List<KeyMapping> create() {
        openWheel = binding("key.radialmenu.open", InputConstants.KEY_R);
        // Unbound by default: the mod exists to stop spending physical keys, so only the wheel claims one.
        nextProfile = binding("key.radialmenu.nextProfile", InputConstants.UNKNOWN.getValue());
        previousProfile = binding("key.radialmenu.previousProfile", InputConstants.UNKNOWN.getValue());
        openEditor = binding("key.radialmenu.openEditor", InputConstants.UNKNOWN.getValue());
        return Arrays.asList(openWheel, nextProfile, previousProfile, openEditor);
    }

    private static KeyMapping binding(String name, int key) {
        //#if <=26.2
        return new KeyMapping(name, InputConstants.Type.KEYSYM, key, CATEGORY);
        //#else
        return new KeyMapping(name, InputConstants.Type.KEYBOARD, key, CATEGORY);
        //#endif
    }
}
