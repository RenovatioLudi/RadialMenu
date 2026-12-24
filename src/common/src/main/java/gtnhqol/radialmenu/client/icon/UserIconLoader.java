package gtnhqol.radialmenu.client.icon;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage;
//#if <=26.3
import net.minecraft.client.renderer.texture.DynamicTexture;
//#else
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//#endif
import gtnhqol.radialmenu.legacy.ResourceLocation;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.profile.ProfileStorage;

/**
 * Icons the player drops into {@code <game folder>/RadialMenu/icons} as PNG files.
 *
 * <p>
 * Loaded on demand and cached: the wheel resolves every visible icon each frame, so re-reading a file per frame is
 * not an option, and neither is retrying a missing one.
 */
public final class UserIconLoader {

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    /** Names that failed to load, remembered so the failure is logged once rather than every frame. */
    private static final Map<String, Boolean> FAILED = new HashMap<>();

    private static int registered;

    //#if >=26.4
    /** What the texture manager is pointed at: from 26.4 it is for its owner to close. */
    private static final Map<ResourceLocation, TextureResources> RESOURCES = new HashMap<>();
    //#endif

    private UserIconLoader() {}

    /** @return a bound texture location, or null when the file is missing or unreadable */
    public static ResourceLocation texture(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return null;
        }
        ResourceLocation cached = TEXTURES.get(fileName);
        if (cached != null) {
            return cached;
        }
        if (FAILED.containsKey(fileName)) {
            return null;
        }

        File file = new File(ProfileStorage.iconsDir(), fileName);
        if (!file.isFile()) {
            FAILED.put(fileName, Boolean.TRUE);
            RadialMenu.LOGGER.warn("Icon file not found: " + file.getAbsolutePath());
            return null;
        }

        try (InputStream in = new FileInputStream(file)) {
            ResourceLocation location = register("icon_" + registered++, NativeImage.read(in));
            TEXTURES.put(fileName, location);
            return location;
        } catch (Exception e) {
            FAILED.put(fileName, Boolean.TRUE);
            RadialMenu.LOGGER.error("Could not load icon " + fileName, e);
            return null;
        }
    }

    private static ResourceLocation register(String name, NativeImage image) {
        ResourceLocation location = new ResourceLocation(RadialMenu.MODID, "dynamic/" + name);
        //#if <=1.21.1
        Minecraft.getInstance()
            .getTextureManager()
            .register(location.game(), new DynamicTexture(image));
        //#elif <=26.3
        Minecraft.getInstance()
            .getTextureManager()
            .register(location.game(), new DynamicTexture(() -> name, image));
        //#else
        TextureResources texture = TextureResources.from2dImage(() -> name, image);
        image.close();
        RESOURCES.put(location, texture);
        Minecraft.getInstance()
            .getTextureManager()
            .registerProvider(location.game(), new ExternalTextureProvider(texture));
        //#endif
        return location;
    }

    /** PNG files currently in the icons folder, for the picker. */
    public static List<String> listFiles() {
        List<String> names = new ArrayList<>();
        File[] files = ProfileStorage.iconsDir()
            .listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && file.getName()
                    .toLowerCase(Locale.ROOT)
                    .endsWith(".png")) {
                    names.add(file.getName());
                }
            }
        }
        Collections.sort(names);
        return names;
    }

    /** Forgets cached textures and past failures, so a newly added file is picked up without a restart. */
    public static void refresh() {
        for (ResourceLocation location : TEXTURES.values()) {
            Minecraft.getInstance()
                .getTextureManager()
                .release(location.game());
            //#if >=26.4
            TextureResources texture = RESOURCES.remove(location);
            if (texture != null) texture.close();
            //#endif
        }
        TEXTURES.clear();
        FAILED.clear();
    }
}
