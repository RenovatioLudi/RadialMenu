package gtnhqol.radialmenu.client.script;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import gtnhqol.radialmenu.client.action.ChatSender;
import gtnhqol.radialmenu.client.icon.GameItems;
import gtnhqol.radialmenu.config.AccentConfig;
import gtnhqol.radialmenu.core.model.AccentCoefficients;
import gtnhqol.radialmenu.core.script.LookTarget;
import gtnhqol.radialmenu.core.script.ScriptContext;
import gtnhqol.radialmenu.core.script.ScriptItem;

/** The one place a script's view of the game is answered from Minecraft. */
public final class ClientScriptContext implements ScriptContext {

    public static final ClientScriptContext INSTANCE = new ClientScriptContext();

    private ClientScriptContext() {}

    /**
     * Every field reads the player afresh.
     *
     * <p>
     * A script outlives the moment it started - that is the whole point of one that waits for a chat reply - so the
     * player may be somewhere else, or gone, by the time it looks.
     */
    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    @Override
    public String playerName() {
        LocalPlayer player = player();
        return player == null ? "" : player.getName()
            .getString();
    }

    /** The original's numbers for the three dimensions it knows, and a stable number for any other. */
    @Override
    public int dimension() {
        LocalPlayer player = player();
        if (player == null) {
            return 0;
        }
        String id = ChatSender.dimension(player.level());
        try {
            return Integer.parseInt(id);
        } catch (NumberFormatException named) {
            return id.hashCode();
        }
    }

    @Override
    public int blockX() {
        LocalPlayer player = player();
        return player == null ? 0 : (int) Math.floor(player.getX());
    }

    @Override
    public int blockY() {
        LocalPlayer player = player();
        return player == null ? 0 : (int) Math.floor(player.getY());
    }

    @Override
    public int blockZ() {
        LocalPlayer player = player();
        return player == null ? 0 : (int) Math.floor(player.getZ());
    }

    @Override
    public double yaw() {
        LocalPlayer player = player();
        return player == null ? 0.0 : player.getYRot();
    }

    @Override
    public double pitch() {
        LocalPlayer player = player();
        return player == null ? 0.0 : player.getXRot();
    }

    @Override
    public double health() {
        LocalPlayer player = player();
        return player == null ? 0.0 : player.getHealth();
    }

    @Override
    public int food() {
        LocalPlayer player = player();
        return player == null ? 0
            : player.getFoodData()
                .getFoodLevel();
    }

    @Override
    public int air() {
        LocalPlayer player = player();
        return player == null ? 0 : player.getAirSupply();
    }

    @Override
    public ScriptItem heldItem() {
        LocalPlayer player = player();
        return player == null ? null : itemOf(player.getMainHandItem(), 0);
    }

    @Override
    public List<ScriptItem> inventory() {
        LocalPlayer player = player();
        if (player == null) {
            return Collections.emptyList();
        }
        //#if <=1.21.1
        List<ItemStack> slots = player.getInventory().items;
        //#else
        List<ItemStack> slots = player.getInventory()
            .getNonEquipmentItems();
        //#endif
        List<ScriptItem> items = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            // Counted from 1, because the script counts from 1 - and the hotbar is the first nine either way.
            ScriptItem item = itemOf(slots.get(i), i + 1);
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    @Override
    public LookTarget lookingAt() {
        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.hitResult;
        if (hit == null || mc.level == null) {
            return null;
        }

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ((BlockHitResult) hit).getBlockPos();
            Block block = mc.level.getBlockState(pos)
                .getBlock();
            return LookTarget.block(
                name(BuiltInRegistries.BLOCK.getKey(block)),
                blockLabel(block),
                0,
                pos.getX(),
                pos.getY(),
                pos.getZ());
        }

        if (hit.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) hit).getEntity();
            return LookTarget.entity(
                name(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())),
                entity.getName()
                    .getString(),
                (int) Math.floor(entity.getX()),
                (int) Math.floor(entity.getY()),
                (int) Math.floor(entity.getZ()));
        }
        return null;
    }

    @Override
    public long worldTime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0L;
        }
        //#if <=1.21.1
        return mc.level.getDayTime();
        //#else
        return mc.level.getDefaultClockTime();
        //#endif
    }

    /**
     * What the player would call where they are: the server's address, or the save's folder.
     *
     * <p>
     * The same thing a profile's auto-bind rules match on, so a script and a rule agree about which server this is.
     */
    @Override
    public String worldName() {
        Minecraft mc = Minecraft.getInstance();
        ServerData server = mc.getCurrentServer();
        if (server != null && server.ip != null) {
            return server.ip;
        }
        if (mc.hasSingleplayerServer()) {
            return name(
                mc.getSingleplayerServer()
                    .getWorldPath(LevelResource.ROOT)
                    .toAbsolutePath()
                    .normalize()
                    .getFileName());
        }
        return "";
    }

    @Override
    public String storeGet(String key) {
        return ScriptStore.get(key);
    }

    /**
     * One stack as a script sees it.
     *
     * <p>
     * The display name is asked for inside a guard: it is the item's own code, and a modded one can throw on a stack
     * built outside the context it expects - the same hazard the icon renderer catches. A name is worth losing; a
     * script is not.
     */
    private static ScriptItem itemOf(ItemStack stack, int slot) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        String id = GameItems.registryName(stack.getItem());
        String label = GameItems.label(stack);
        return new ScriptItem(id, stack.getDamageValue(), stack.getCount(), label.isEmpty() ? id : label, slot);
    }

    private static String blockLabel(Block block) {
        try {
            return block.getName()
                .getString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String name(Object value) {
        return value == null ? "" : value.toString();
    }

    @Override
    public AccentCoefficients accentCoefficients() {
        return AccentConfig.coefficients();
    }
}
