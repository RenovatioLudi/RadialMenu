package gtnhqol.radialmenu.client.icon;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.profile.ProfileStorage;
import gtnhqol.radialmenu.legacy.ResourceLocation;

/**
 * The face off a player's skin, kept after they log off.
 *
 * <p>
 * A head is learned rather than looked up: while that player is loaded on the client, what the server said about their
 * skin is written to {@code RadialMenu/cache/heads}. That is the whole point: an entry naming a person is at its most
 * useful when they are not around, and a head that went blank the moment they left would be blank exactly then. The
 * cache is refreshed whenever they are back and in range, so a changed skin catches up on its own.
 *
 * <p>
 * The original keeps a picture of the face, cut out of the loaded skin. The game now fetches and keeps skins itself
 * from a profile's own description, so that description is what is kept here.
 */
public final class PlayerHeadIcons {

    /** How often a head is read again while its player is here, in milliseconds. */
    private static final long REFRESH_MS = 10_000L;

    private static final Gson GSON = new Gson();

    private static final Map<String, Head> HEADS = new HashMap<>();

    private PlayerHeadIcons() {}

    /** What is kept about one player, as it is written to disk. */
    private static final class Saved {

        String name;
        String uuid;
        String textures;
        String signature;
    }

    private static final class Head {

        Saved saved;
        long lastAttempt;
    }

    /**
     * The skin to cut the face from for a name, or null while there is nothing to draw.
     *
     * <p>
     * Null rather than a stand-in head: the player may simply not have been seen yet, and a Steve face that later
     * turned into somebody is worse than a slot that was briefly empty.
     */
    public static ResourceLocation skin(String name) {
        String key = key(name);
        if (key == null) {
            return null;
        }

        Head head = HEADS.get(key);
        if (head == null) {
            head = new Head();
            head.saved = load(key);
            HEADS.put(key, head);
        }

        AbstractClientPlayer player = findLoaded(key);
        if (player != null) {
            if (System.currentTimeMillis() - head.lastAttempt >= REFRESH_MS) {
                head.lastAttempt = System.currentTimeMillis();
                learn(key, player.getGameProfile(), head);
            }
            return skinOf(player);
        }
        return head.saved == null ? null : skinOf(head.saved);
    }

    private static ResourceLocation skinOf(AbstractClientPlayer player) {
        //#if <=1.20.1
        return wrap(player.getSkinTextureLocation());
        //#elif <=1.21.1
        return wrap(player.getSkin().texture());
        //#else
        return wrap(player.getSkin().body().texturePath());
        //#endif
    }

    private static ResourceLocation skinOf(Saved saved) {
        try {
            GameProfile profile = profile(saved);
            //#if <=1.20.1
            return wrap(Minecraft.getInstance().getSkinManager().getInsecureSkinLocation(profile));
            //#elif <=1.21.1
            return wrap(Minecraft.getInstance().getSkinManager().getInsecureSkin(profile).texture());
            //#else
            return wrap(Minecraft.getInstance().getSkinManager().createLookup(profile, false).get().body()
                .texturePath());
            //#endif
        } catch (RuntimeException broken) {
            // A head is decoration. A hand-edited cache file must not take the wheel with it.
            return null;
        }
    }

    private static ResourceLocation wrap(Object location) {
        return new ResourceLocation(location.toString());
    }

    private static GameProfile profile(Saved saved) {
        //#if <=1.21.1
        GameProfile profile = new GameProfile(UUID.fromString(saved.uuid), saved.name);
        if (saved.textures != null) {
            profile.getProperties()
                .put("textures", new Property("textures", saved.textures, saved.signature));
        }
        return profile;
        //#else
        com.google.common.collect.ImmutableListMultimap<String, Property> properties = saved.textures == null
            ? com.google.common.collect.ImmutableListMultimap.of()
            : com.google.common.collect.ImmutableListMultimap.of("textures",
                new Property("textures", saved.textures, saved.signature));
        return new GameProfile(UUID.fromString(saved.uuid), saved.name,
            new com.mojang.authlib.properties.PropertyMap(properties));
        //#endif
    }

    private static void learn(String key, GameProfile profile, Head head) {
        Saved now = new Saved();
        //#if <=1.20.1
        now.name = profile.getName();
        now.uuid = String.valueOf(profile.getId());
        for (Property property : profile.getProperties()
            .get("textures")) {
            now.textures = property.getValue();
            now.signature = property.getSignature();
        }
        //#elif <=1.21.1
        now.name = profile.getName();
        now.uuid = String.valueOf(profile.getId());
        for (Property property : profile.getProperties()
            .get("textures")) {
            now.textures = property.value();
            now.signature = property.signature();
        }
        //#else
        now.name = profile.name();
        now.uuid = String.valueOf(profile.id());
        for (Property property : profile.properties()
            .get("textures")) {
            now.textures = property.value();
            now.signature = property.signature();
        }
        //#endif

        String json = GSON.toJson(now);
        if (head.saved != null && GSON.toJson(head.saved)
            .equals(json)) {
            return;
        }
        head.saved = now;
        File file = headFile(key);
        try {
            Files.createDirectories(file.getParentFile()
                .toPath());
            Files.write(file.toPath(), json.getBytes(StandardCharsets.UTF_8));
        } catch (Exception failure) {
            RadialMenu.LOGGER.warn("Could not cache the head of " + key, failure);
        }
    }

    private static Saved load(String key) {
        File file = headFile(key);
        if (!file.isFile()) {
            return null;
        }
        try {
            Saved saved = GSON.fromJson(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8),
                Saved.class);
            return saved == null || saved.uuid == null || saved.name == null ? null : saved;
        } catch (Exception failure) {
            RadialMenu.LOGGER.warn("Could not read the cached head of " + key, failure);
            return null;
        }
    }

    /** Names a head is already known for, for the picker. Sorted, because it is a list someone reads. */
    public static List<String> listCached() {
        List<String> names = new ArrayList<>();
        File[] files = headsDir().listFiles();
        if (files != null) {
            for (File file : files) {
                String fileName = file.getName();
                if (file.isFile() && fileName.toLowerCase(Locale.ROOT)
                    .endsWith(".json")) {
                    names.add(fileName.substring(0, fileName.length() - 5));
                }
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** Names of the players the client currently has loaded, for the picker. */
    public static List<String> listLoaded() {
        List<String> names = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return names;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            names.add(nameOf(player));
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** Forgets every head held in memory, so the next draw reads the folder again. */
    public static void refresh() {
        HEADS.clear();
    }

    private static String nameOf(AbstractClientPlayer player) {
        //#if <=1.21.1
        return player.getGameProfile()
            .getName();
        //#else
        return player.getGameProfile()
            .name();
        //#endif
    }

    /** The loaded player going by this name, or null when nobody here does. */
    private static AbstractClientPlayer findLoaded(String key) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            if (key.equals(key(nameOf(player)))) {
                return player;
            }
        }
        return null;
    }

    /**
     * What a name is filed under: lower case, and nothing a file system could object to.
     *
     * <p>
     * Lower case because the player types the name and the server capitalises it, and those should not be two
     * different heads. Anything outside a plain name becomes an underscore rather than being refused - a server
     * that allows such names should still get a head out of this.
     */
    private static String key(String name) {
        if (name == null) {
            return null;
        }
        String trimmed = name.trim()
            .toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder(trimmed.length());
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            builder.append((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' ? c : '_');
        }
        return builder.toString();
    }

    private static File headsDir() {
        return new File(new File(ProfileStorage.rootDir(), "cache"), "heads");
    }

    private static File headFile(String key) {
        return new File(headsDir(), key + ".json");
    }
}
