package gtnhqol.radialmenu.client.input;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Finds a {@link KeyMapping} from what a profile stored.
 *
 * <p>
 * Bindings are stored by their description key - {@code key.inventory} and the like - because that is the one
 * identifier that survives the player rebinding the key, which is the entire point of this mod. The category is stored
 * alongside only to break ties between two mods that picked the same description.
 */
public final class KeyBindingLookup {

    private KeyBindingLookup() {}

    /** Every registered binding, vanilla and modded alike. */
    public static List<KeyMapping> all() {
        List<KeyMapping> bindings = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && mc.options.keyMappings != null) {
            Collections.addAll(bindings, mc.options.keyMappings);
        }
        return bindings;
    }

    /** The category as a profile stores it, and as its translation key. */
    public static String categoryOf(KeyMapping binding) {
        //#if <=1.21.1
        return binding.getCategory();
        //#else
        return binding.getCategory()
            .id()
            .toLanguageKey("key.category");
        //#endif
    }

    /**
     * Resolves a stored reference, preferring an exact description plus category match and falling back to description
     * alone.
     *
     * @return the binding, or null if no mod provides it any more
     */
    public static KeyMapping find(String description, String category) {
        if (description == null || description.isEmpty()) {
            return null;
        }
        KeyMapping descriptionOnlyMatch = null;
        for (KeyMapping binding : all()) {
            if (!description.equalsIgnoreCase(binding.getName())) {
                continue;
            }
            if (category != null && !category.isEmpty() && category.equalsIgnoreCase(categoryOf(binding))) {
                return binding;
            }
            if (descriptionOnlyMatch == null) {
                descriptionOnlyMatch = binding;
            }
        }
        return descriptionOnlyMatch;
    }

    /** True when the binding has no physical key assigned - the case this mod exists to cover. */
    public static boolean isUnbound(KeyMapping binding) {
        return binding != null && binding.isUnbound();
    }
}
