package gtnhqol.radialmenu.client.extra;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
//#if <=1.21.1
import net.minecraft.world.inventory.ClickType;
//#else
import net.minecraft.world.inventory.ContainerInput;
//#endif
import net.minecraft.world.item.ItemStack;

import gtnhqol.radialmenu.client.icon.GameItems;
import gtnhqol.radialmenu.client.input.KeyInjector;
import gtnhqol.radialmenu.legacy.Mc;

/**
 * Uses an item from anywhere in the inventory: brings it to hand, presses the use key as a player would, and goes
 * back to what was held before.
 *
 * <p>
 * Food and potions are held down until they are finished. Something held for as long as the player likes - a bow, a
 * shield, a spyglass - is only brought to hand and left there.
 */
public final class ItemUse {

    /** Longer than any meal takes. Anything that would be held past this is not used on its own. */
    private static final int LONGEST_USE = 200;

    /** Ticks after the use before the old item comes back. */
    private static final int SETTLE = 4;

    private enum Stage {
        READY,
        PRESSED,
        HOLDING,
        SETTLING
    }

    private static final class Task {

        LocalPlayer player;
        /** The hotbar slot that was selected, and the one the item is used from. */
        int previous;
        int used;
        /** The inventory menu slot the item was swapped out of, or -1. */
        int swappedFrom = -1;
        Stage stage = Stage.READY;
        int ticks;
    }

    private static Task task;

    private ItemUse() {}

    public static boolean start(String id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || task != null) {
            return false;
        }
        ItemStack wanted = GameItems.stack(id, 0);
        if (wanted.isEmpty()) {
            return false;
        }
        int slot = find(player, id, wanted);
        if (slot < 0) {
            Mc.overlay(Component.translatable("radialmenu.extra.missing", GameItems.label(wanted)));
            return true;
        }

        Task next = new Task();
        next.player = player;
        next.previous = selected(player);
        if (slot >= 36 && slot < 45) {
            next.used = slot - 36;
        } else {
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried()
                .isEmpty()) {
                return false;
            }
            next.used = next.previous;
            next.swappedFrom = slot;
            swap(player, slot, next.used);
        }
        select(player, next.used);
        task = next;
        return true;
    }

    /** The inventory menu slot holding the item: hotbar first, and the very kind before another of the same item. */
    private static int find(LocalPlayer player, String id, ItemStack wanted) {
        int[] order = new int[37];
        for (int i = 0; i < 9; i++) {
            order[i] = 36 + i;
        }
        for (int i = 0; i < 27; i++) {
            order[9 + i] = 9 + i;
        }
        order[36] = 45;
        for (boolean exact : new boolean[] { true, false }) {
            for (int slot : order) {
                ItemStack there = player.inventoryMenu.getSlot(slot)
                    .getItem();
                if (there.isEmpty()) {
                    continue;
                }
                if (exact ? GameItems.idOf(there)
                    .equals(id) : there.getItem() == wanted.getItem()) {
                    return slot;
                }
            }
        }
        return -1;
    }

    /** Each client tick, after actions have run. */
    public static void onClientTick() {
        Task current = task;
        if (current == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        KeyMapping use = mc.options.keyUse;
        if (mc.player != current.player) {
            KeyInjector.release(use);
            task = null;
            return;
        }
        current.ticks++;
        switch (current.stage) {
            case READY:
                // The first tick is the one the slot was selected in. The use key is not read behind a screen.
                if (current.ticks >= 2 && Mc.screen() == null) {
                    KeyInjector.press(use);
                    advance(current, Stage.PRESSED);
                }
                break;
            case PRESSED:
                if (current.player.isUsingItem() && current.player.getUseItemRemainingTicks() > LONGEST_USE) {
                    KeyInjector.release(use);
                    task = null;
                } else if (current.player.isUsingItem()) {
                    KeyInjector.hold(use);
                    advance(current, Stage.HOLDING);
                } else {
                    KeyInjector.release(use);
                    advance(current, Stage.SETTLING);
                }
                break;
            case HOLDING:
                if (current.player.isUsingItem() && current.ticks <= LONGEST_USE) {
                    KeyInjector.hold(use);
                } else {
                    KeyInjector.release(use);
                    advance(current, Stage.SETTLING);
                }
                break;
            case SETTLING:
            default:
                if (current.ticks >= SETTLE) {
                    restore(current);
                }
                break;
        }
    }

    private static void advance(Task current, Stage stage) {
        current.stage = stage;
        current.ticks = 0;
    }

    private static void restore(Task current) {
        LocalPlayer player = current.player;
        if (current.swappedFrom >= 0) {
            // Another container has its own slot numbers: wait until it is shut.
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried()
                .isEmpty()) {
                return;
            }
            swap(player, current.swappedFrom, current.used);
        }
        // A player who has since picked another slot keeps it.
        if (selected(player) == current.used) {
            select(player, current.previous);
        }
        task = null;
    }

    private static int selected(LocalPlayer player) {
        //#if <=1.21.1
        return player.getInventory().selected;
        //#else
        return player.getInventory()
            .getSelectedSlot();
        //#endif
    }

    private static void select(LocalPlayer player, int slot) {
        //#if <=1.21.1
        player.getInventory().selected = slot;
        //#else
        player.getInventory()
            .setSelectedSlot(slot);
        //#endif
    }

    /** The number-key swap over a slot, between that slot and a hotbar one. */
    private static void swap(LocalPlayer player, int slot, int hotbar) {
        Minecraft mc = Minecraft.getInstance();
        //#if <=1.21.1
        mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, slot, hotbar, ClickType.SWAP, player);
        //#else
        mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, player);
        //#endif
    }
}
