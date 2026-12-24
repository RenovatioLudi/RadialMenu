package gtnhqol.radialmenu.client.icon;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import gtnhqol.radialmenu.RadialMenu;

/**
 * Drops cached icon data whenever resources are reloaded.
 *
 * <p>
 * Without this, swapping a resource pack that overrides the sprite sheet would leave the atlas coordinates and the
 * resolved item stacks from the previous pack in place - the texture changes underneath while the mod keeps drawing
 * with stale offsets.
 */
public class IconResourceReloadHandler implements ResourceManagerReloadListener {

    public static void register() {
        ResourceManager manager = Minecraft.getInstance()
            .getResourceManager();

        if (manager instanceof ReloadableResourceManager) {
            ((ReloadableResourceManager) manager).registerReloadListener(new IconResourceReloadHandler());
        } else {
            RadialMenu.LOGGER.warn("Resource manager is not reloadable; icon caches will not refresh on pack changes");
        }
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        SpriteAtlas.invalidate();
        PotionIcons.invalidate();
        IconRenderer.clearCache();
    }
}
