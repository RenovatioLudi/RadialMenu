package gtnhqol.radialmenu.client.icon;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.world.item.ItemStack;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.profile.ProfileManager;
import gtnhqol.radialmenu.config.ColorConfig;
import gtnhqol.radialmenu.core.Colors;
import gtnhqol.radialmenu.core.model.IconSpec;
import gtnhqol.radialmenu.core.model.StyleResolver;
import gtnhqol.radialmenu.core.model.WheelColors;
import gtnhqol.radialmenu.legacy.Gfx;
import gtnhqol.radialmenu.legacy.ResourceLocation;

/**
 * Draws whatever a slot's {@link IconSpec} points at.
 *
 * <p>
 * Item lookups are cached because the wheel resolves every visible icon on every frame, and a miss - a registry name
 * belonging to a mod that is no longer installed - would otherwise be retried just as often.
 */
public final class IconRenderer {

    public static final int ICON_SIZE = 16;

    private static final Map<String, ItemStack> ITEM_CACHE = new HashMap<>();

    /** Items whose own renderer threw. Drawing one is left to the mod that owns it, and some of them cannot. */
    private static final Set<String> UNRENDERABLE = new HashSet<>();

    private IconRenderer() {}

    /**
     * Draws a 16x16 icon with its top-left corner at the given position.
     *
     * <p>
     * Sixteen, not the size the wheel is configured with: the callers of this one are the editors, whose cells are
     * measured in {@code Ui} and have nothing to do with how large the player wants icons in the world.
     */
    public static void draw(IconSpec icon, int x, int y) {
        draw(icon, x, y, ICON_SIZE);
    }

    public static void draw(IconSpec icon, int x, int y, int size) {
        if (icon == null || icon.id == null) {
            return;
        }
        switch (icon.kind) {
            case ITEM:
                drawItem(icon, x, y, size);
                break;
            case SPRITE:
                drawSprite(icon, x, y, size);
                break;
            case FILE:
                drawFile(icon, x, y, size);
                break;
            case EFFECT:
                drawEffect(icon, x, y, size);
                break;
            case PLAYER:
                drawPlayerHead(icon, x, y, size);
                break;
            default:
                break;
        }
    }

    private static void drawItem(IconSpec icon, int x, int y, int size) {
        if (UNRENDERABLE.contains(key(icon))) {
            return;
        }
        ItemStack stack = resolveItem(icon);
        if (stack.isEmpty()) {
            return;
        }
        // The item renderer draws sixteen pixels square and takes no size, so the size is in the matrix instead.
        float scale = size / (float) ICON_SIZE;
        Gfx.push();
        try {
            Gfx.translate(x, y);
            Gfx.scale(scale, scale);
            Gfx.item(stack, 0, 0);
        } catch (Throwable failure) {
            // Another mod's item renderer may not cope with a bare stack. Remembered rather than merely caught: the
            // picker redraws every frame, so without this the log fills at sixty stack traces a second.
            UNRENDERABLE.add(key(icon));
            RadialMenu.LOGGER.warn("Item '" + icon.id + "' cannot be drawn as an icon", failure);
        } finally {
            Gfx.pop();
        }
    }

    /**
     * Tint for a sprite: its own colour if it has one, otherwise the profile's, otherwise the mod's config.
     *
     * <p>
     * Only sprites go through this. They are monochrome by design, so a colour is the only thing distinguishing
     * them; items carry their own, and a player's PNG is left as drawn.
     */
    /**
     * Tint for an icon that takes one.
     *
     * <p>
     * A null colour means the artwork keeps its own - that is what the PNG tab's "keep original colours" sets, and
     * it is deliberately different from an empty one, which means inherit.
     */
    private static int tintFor(IconSpec icon) {
        return icon.color == null ? 0xFFFFFF : resolveTint(icon.color);
    }

    /**
     * The same resolution for a bare colour string, so the editor can show what inheriting will look like.
     *
     * <p>
     * Asked of the same resolver the wheel uses rather than walking the chain again here. The chain had two
     * implementations once, and they drifted.
     */
    public static int resolveTint(String override) {
        WheelColors colors = StyleResolver.resolve(ColorConfig.defaultColors(), ProfileManager.active().style, null);
        return Colors.over(override, colors.icon) & 0x00FFFFFF;
    }

    private static void drawSprite(IconSpec icon, int x, int y, int size) {
        SpriteAtlas.Sprite sprite = SpriteAtlas.find(icon.id);
        if (sprite == null) {
            return;
        }
        Gfx.texture(SpriteAtlas.TEXTURE, x, y, size, size, SpriteAtlas.minU(sprite), SpriteAtlas.minV(sprite),
            SpriteAtlas.maxU(sprite), SpriteAtlas.maxV(sprite), 0xFF000000 | tintFor(icon));
    }

    /**
     * An effect icon, the one the game shows in the inventory.
     *
     * <p>
     * Untinted, like an item: the artwork is already coloured, and a tint would only muddy it.
     */
    private static void drawEffect(IconSpec icon, int x, int y, int size) {
        ResourceLocation texture = PotionIcons.texture(icon.id);
        if (texture != null) {
            drawWhole(texture, x, y, size, 0xFFFFFF);
        }
    }

    /**
     * The face off a player's skin.
     *
     * <p>
     * Untinted, like an item: it is somebody's own artwork. Nothing is drawn for a name never seen - a slot briefly
     * without its picture is better than a wrong head that then changes.
     */
    private static void drawPlayerHead(IconSpec icon, int x, int y, int size) {
        ResourceLocation skin = PlayerHeadIcons.skin(icon.id);
        if (skin == null) {
            return;
        }
        float unit = 1.0F / 64.0F;
        // The face, then the hat layer over it.
        Gfx.texture(skin, x, y, size, size, 8 * unit, 8 * unit, 16 * unit, 16 * unit, 0xFFFFFFFF);
        Gfx.texture(skin, x, y, size, size, 40 * unit, 8 * unit, 48 * unit, 16 * unit, 0xFFFFFFFF);
    }

    private static void drawFile(IconSpec icon, int x, int y, int size) {
        ResourceLocation texture = UserIconLoader.texture(icon.id);
        if (texture == null) {
            return;
        }
        // Same resolution as a sprite: an explicit colour wins, an empty one inherits the profile and then the
        // config, and a null one leaves the image exactly as it was drawn.
        drawWhole(texture, x, y, size, tintFor(icon));
    }

    private static void drawWhole(ResourceLocation texture, int x, int y, int size, int rgb) {
        Gfx.texture(texture, x, y, size, size, 0.0F, 0.0F, 1.0F, 1.0F, 0xFF000000 | rgb);
    }

    /** Identifies an item icon, so the cache and the unrenderable list agree on what "the same item" means. */
    private static String key(IconSpec icon) {
        return icon.id + "#" + icon.meta;
    }

    private static ItemStack resolveItem(IconSpec icon) {
        return ITEM_CACHE.computeIfAbsent(key(icon), k -> GameItems.stack(icon.id, icon.meta));
    }

    /** Drops cached lookups, for when the editor wants a freshly typed registry name re-resolved. */
    public static void clearCache() {
        ITEM_CACHE.clear();
        UNRENDERABLE.clear();
        UserIconLoader.refresh();
        PlayerHeadIcons.refresh();
    }
}
