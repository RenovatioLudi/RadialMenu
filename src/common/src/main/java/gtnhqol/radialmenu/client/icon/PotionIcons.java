package gtnhqol.radialmenu.client.icon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

import gtnhqol.radialmenu.legacy.ResourceLocation;

/**
 * The status-effect icons, read out of the effect registry, which covers modded effects too.
 *
 * <p>
 * Identified by the effect's translation key, as the original identifies a potion by its unlocalized name. The
 * original's own names ({@code potion.moveSpeed}) are still understood, so a profile written for it keeps its icons.
 */
public final class PotionIcons {

    /** The original's names for the effects it could show. */
    private static final String[] LEGACY = { "potion.moveSpeed", "speed", "potion.moveSlowdown", "slowness",
        "potion.digSpeed", "haste", "potion.digSlowDown", "mining_fatigue", "potion.damageBoost", "strength",
        "potion.heal", "instant_health", "potion.harm", "instant_damage", "potion.jump", "jump_boost",
        "potion.confusion", "nausea", "potion.regeneration", "regeneration", "potion.resistance", "resistance",
        "potion.fireResistance", "fire_resistance", "potion.waterBreathing", "water_breathing", "potion.invisibility",
        "invisibility", "potion.blindness", "blindness", "potion.nightVision", "night_vision", "potion.hunger",
        "hunger", "potion.weakness", "weakness", "potion.poison", "poison", "potion.wither", "wither",
        "potion.healthBoost", "health_boost", "potion.absorption", "absorption", "potion.saturation", "saturation" };

    /** Effect name, under every spelling, to the texture that shows it. */
    private static final Map<String, ResourceLocation> BY_NAME = new HashMap<>();

    private static List<String> names;

    private PotionIcons() {}

    /** Every effect that has an icon, in registry order. */
    public static List<String> list() {
        load();
        return names;
    }

    /** The picture of an effect, or null for a name that means nothing here. */
    public static ResourceLocation texture(String name) {
        load();
        return BY_NAME.get(name);
    }

    private static void load() {
        if (names != null) {
            return;
        }
        names = new ArrayList<>();
        for (MobEffect effect : BuiltInRegistries.MOB_EFFECT) {
            String key = String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(effect));
            int colon = key.indexOf(':');
            ResourceLocation texture = new ResourceLocation(key.substring(0, colon),
                "textures/mob_effect/" + key.substring(colon + 1) + ".png");
            // An effect with no icon has nothing to show.
            if (Minecraft.getInstance()
                .getResourceManager()
                .getResource(texture.game())
                .isEmpty()) {
                continue;
            }
            names.add(effect.getDescriptionId());
            BY_NAME.put(effect.getDescriptionId(), texture);
            BY_NAME.put(key, texture);
        }
        for (int i = 0; i < LEGACY.length; i += 2) {
            ResourceLocation texture = BY_NAME.get("minecraft:" + LEGACY[i + 1]);
            if (texture != null) {
                BY_NAME.put(LEGACY[i], texture);
            }
        }
    }

    /** Dropped when resources reload, since a pack can add or take away the pictures. */
    public static void invalidate() {
        names = null;
        BY_NAME.clear();
    }
}
