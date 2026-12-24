package gtnhqol.radialmenu.client.icon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.brigadier.StringReader;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.SharedConstants;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//#if >1.20.1
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
//#endif

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.legacy.ResourceLocation;

/**
 * Items by name, the way an icon stores them.
 *
 * <p>
 * The original names an item by its registry name and metadata. Metadata is gone from the game, so a kind of item
 * that was a number is now either an item of its own or the same item carrying a component, and the name says which in
 * the syntax {@code /give} takes. Old names with a number are still read, through the game's own upgrade table.
 */
public final class GameItems {

    /** One kind of item, as the picker lists it. */
    public static final class Kind {

        public final String id;
        public final String label;
        public final int numericId;

        Kind(String id, String label, int numericId) {
            this.id = id;
            this.label = label;
            this.numericId = numericId;
        }
    }

    private GameItems() {}

    /** The stack a name means, or an empty one for a name that means nothing here. */
    public static ItemStack stack(String id, int meta) {
        if (id == null || id.isEmpty()) return ItemStack.EMPTY;
        try {
            if (id.indexOf('[') >= 0 || id.indexOf('{') >= 0) return parse(id);
            Item item = meta > 0 ? null : lookup(id);
            if (item != null) return new ItemStack(item);
            return UPGRADED.computeIfAbsent(id + '#' + meta, k -> upgrade(qualified(id), Math.max(0, meta))).copy();
        } catch (Exception broken) {
            RadialMenu.LOGGER.warn("Unknown item '{}'", id, broken);
            return ItemStack.EMPTY;
        }
    }

    /** Old names already looked up: the game's upgrade is too slow to run for every frame. */
    private static final Map<String, ItemStack> UPGRADED = new HashMap<>();

    /** The item's 1.7.10 version. */
    private static final int OLD_DATA_VERSION = 99;

    /** An old name and its number, taken through the upgrade the game gives an old world. */
    private static ItemStack upgrade(String id, int meta) {
        ItemStack stack = id.equals("minecraft:spawn_egg") ? spawnEgg(meta) : upgradeOld(id, meta);
        if (stack.isEmpty()) RadialMenu.LOGGER.warn("Unknown item '{}' with metadata {}", id, meta);
        return stack;
    }

    /** 1.7.10 numbered its spawn eggs by entity. The game's upgrade fails on these on some versions. */
    private static ItemStack spawnEgg(int meta) {
        String[] mobs = SPAWN_EGGS.split(" ");
        for (int i = 0; i < mobs.length; i += 2) {
            if (Integer.parseInt(mobs[i]) != meta) continue;
            Item egg = lookup("minecraft:" + mobs[i + 1] + "_spawn_egg");
            return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
        }
        return ItemStack.EMPTY;
    }

    private static final String SPAWN_EGGS = "50 creeper 51 skeleton 52 spider 54 zombie 55 slime 56 ghast "
        + "57 zombified_piglin 58 enderman 59 cave_spider 60 silverfish 61 blaze 62 magma_cube 65 bat 66 witch "
        + "90 pig 91 sheep 92 cow 93 chicken 94 squid 95 wolf 96 mooshroom 98 ocelot 100 horse 120 villager";

    private static ItemStack upgradeOld(String id, int meta) {
        CompoundTag old = new CompoundTag();
        old.putString("id", id);
        old.putByte("Count", (byte) 1);
        old.putShort("Damage", (short) meta);
        // Without a tag the upgrade does not read a potion's number.
        old.put("tag", new CompoundTag());
        //#if <=1.21.1
        int current = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        //#else
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        //#endif
        Tag upgraded = DataFixers.getDataFixer()
            .update(References.ITEM_STACK, new Dynamic<Tag>(NbtOps.INSTANCE, old), OLD_DATA_VERSION, current)
            .getValue();
        //#if <=1.20.1
        return ItemStack.of((CompoundTag) upgraded);
        //#else
        return ItemStack.CODEC.parse(registries().createSerializationContext(NbtOps.INSTANCE), upgraded)
            .result()
            .orElse(ItemStack.EMPTY);
        //#endif
    }

    private static String qualified(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    private static Item lookup(String id) {
        try {
            return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id).game()).orElse(null);
        } catch (RuntimeException notAName) {
            return null;
        }
    }

    public static String registryName(Item item) {
        return String.valueOf(BuiltInRegistries.ITEM.getKey(item));
    }

    /** The name a stack is stored under: its item, and whatever else makes it a different thing to look at. */
    public static String idOf(ItemStack stack) {
        String name = registryName(stack.getItem());
        //#if <=1.20.1
        CompoundTag tag = stack.getTag();
        if (tag == null) return name;
        CompoundTag kept = new CompoundTag();
        for (String key : new String[] { "Potion", "CustomPotionColor", "StoredEnchantments", "instrument",
            "SkullOwner", "Effects" }) {
            if (tag.contains(key)) kept.put(key, tag.get(key).copy());
        }
        if (tag.getCompound("EntityTag").contains("variant")) kept.put("EntityTag", tag.getCompound("EntityTag").copy());
        return kept.isEmpty() ? name : name + kept;
        //#else
        List<String> parts = new ArrayList<>();
        addComponent(parts, stack, DataComponents.POTION_CONTENTS);
        addComponent(parts, stack, DataComponents.STORED_ENCHANTMENTS);
        addComponent(parts, stack, DataComponents.INSTRUMENT);
        addComponent(parts, stack, DataComponents.SUSPICIOUS_STEW_EFFECTS);
        addComponent(parts, stack, DataComponents.PROFILE);
        // The one other variant that has an icon of its own: the painting, or before 1.21.11 an entity's data.
        addComponent(parts, stack, VARIANT);
        return parts.isEmpty() ? name : name + '[' + String.join(",", parts) + ']';
        //#endif
    }

    /** What else tells two stacks of one kind apart when putting a set on: name, enchantments, armour trim. */
    public static String detailOf(ItemStack stack) {
        //#if <=1.20.1
        CompoundTag tag = stack.getTag();
        if (tag == null) return "";
        CompoundTag kept = new CompoundTag();
        for (String key : new String[] { "display", "Enchantments", "Trim" }) {
            if (tag.contains(key)) kept.put(key, tag.get(key).copy());
        }
        return kept.isEmpty() ? "" : kept.toString();
        //#else
        List<String> parts = new ArrayList<>();
        addComponent(parts, stack, DataComponents.CUSTOM_NAME);
        addComponent(parts, stack, DataComponents.ENCHANTMENTS);
        addComponent(parts, stack, DataComponents.TRIM);
        return String.join(",", parts);
        //#endif
    }

    //#if <=1.20.1
    //#elif <=1.21.1
    private static final DataComponentType<?> VARIANT = DataComponents.ENTITY_DATA;
    //#else
    private static final DataComponentType<?> VARIANT = DataComponents.PAINTING_VARIANT;
    //#endif

    //#if >1.20.1
    private static <T> void addComponent(List<String> parts, ItemStack stack, DataComponentType<T> type) {
        T value = stack.get(type);
        // The same as a plain stack of the item: nothing to say about it.
        if (value == null || value.equals(stack.getItem().components().get(type))) return;
        type.codecOrThrow()
            .encodeStart(registries().createSerializationContext(NbtOps.INSTANCE), value)
            .result()
            .ifPresent(tag -> parts.add(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type) + "=" + tag));
    }

    private static HolderLookup.Provider registries() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null ? mc.level.registryAccess()
            : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
    //#endif

    private static ItemStack parse(String text) throws Exception {
        //#if <=1.20.1
        ItemParser.ItemResult result = ItemParser.parseForItem(BuiltInRegistries.ITEM.asLookup(),
            new StringReader(text));
        ItemStack stack = new ItemStack(result.item());
        if (result.nbt() != null) stack.setTag(result.nbt());
        return stack;
        //#elif <=1.21.1
        ItemParser.ItemResult result = new ItemParser(registries()).parse(new StringReader(text));
        return new ItemStack(result.item(), 1, result.components());
        //#else
        return new ItemParser(registries()).parse(new StringReader(text)).createItemStack(1);
        //#endif
    }

    /**
     * Every item and the kinds of it the creative menu offers: vanilla first, then mods by id, each in the order its
     * author registered things. Without a world there is no creative menu to ask, and each item is listed once.
     */
    public static List<Kind> all() {
        Map<Item, Set<String>> kinds = new LinkedHashMap<>();
        Map<String, List<Item>> byMod = new LinkedHashMap<>();
        byMod.put("minecraft", new ArrayList<>());
        List<String> mods = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (new ItemStack(item).isEmpty()) continue;
            String name = registryName(item);
            String mod = name.substring(0, Math.max(0, name.indexOf(':')));
            if (!byMod.containsKey(mod)) byMod.put(mod, new ArrayList<>());
            byMod.get(mod).add(item);
        }
        mods.addAll(byMod.keySet());
        mods.remove("minecraft");
        Collections.sort(mods, String.CASE_INSENSITIVE_ORDER);
        mods.add(0, "minecraft");

        for (ItemStack stack : creativeStacks()) {
            kinds.computeIfAbsent(stack.getItem(), k -> new LinkedHashSet<>()).add(idOf(stack));
        }

        List<Kind> out = new ArrayList<>();
        for (String mod : mods) {
            for (Item item : byMod.get(mod)) {
                Set<String> ids = kinds.get(item);
                if (ids == null) ids = Collections.singleton(registryName(item));
                int numericId = BuiltInRegistries.ITEM.getId(item);
                for (String id : ids) {
                    out.add(new Kind(id, label(stack(id, 0)), numericId));
                }
            }
        }
        return out;
    }

    /** The game's name for a stack. It is the item's own code, so it can throw. */
    public static String label(ItemStack stack) {
        try {
            return stack.getHoverName().getString();
        } catch (Throwable broken) {
            return "";
        }
    }

    private static List<ItemStack> creativeStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return stacks;
        try {
            CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(),
                mc.player.canUseGameMasterBlocks(), mc.level.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                if (tab.getType() == CreativeModeTab.Type.CATEGORY) stacks.addAll(tab.getDisplayItems());
            }
        } catch (Throwable broken) {
            // Another mod's tab. The registry is still worth listing.
            RadialMenu.LOGGER.warn("Could not read the creative menu", broken);
        }
        return stacks;
    }
}
