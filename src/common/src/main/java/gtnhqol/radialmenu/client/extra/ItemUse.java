package gtnhqol.radialmenu.client.extra;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
//#if <=1.21.1
import net.minecraft.world.inventory.ClickType;
//#else
import net.minecraft.world.inventory.ContainerInput;
//#endif
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import gtnhqol.radialmenu.client.icon.GameItems;
import gtnhqol.radialmenu.client.input.InputPassthrough;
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

    /** How long to wait for another screen to close before giving up. */
    private static final int LONGEST_WAIT = 100;

    private enum Stage {
        READY,
        PRESSED,
        HOLDING,
        SETTLING
    }

    private static final class Task {

        LocalPlayer player;
        /** The server the task was started on: a new player on it has the same inventory, one elsewhere does not. */
        ClientPacketListener connection;
        /** The hotbar slot that was selected, and the one the item is used from. */
        int previous;
        int used;
        /** The inventory menu slot the item was swapped out of, or -1. */
        int swappedFrom = -1;
        /** What that swap put there. */
        Item displaced;
        Item item;
        Stage stage = Stage.READY;
        int ticks;
    }

    private static Task task;

    /** Items asked for while another was in use, in order. */
    private static final Deque<String> QUEUE = new ArrayDeque<>();

    private ItemUse() {}

    public static boolean start(String id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        ItemStack wanted = GameItems.stack(id, 0);
        if (wanted.isEmpty()) {
            return false;
        }
        if (task != null) {
            QUEUE.add(id);
            return true;
        }
        int slot = find(player, id, wanted);
        if (slot < 0) {
            Mc.overlay(Component.translatable("radialmenu.extra.missing", GameItems.label(wanted)));
            return true;
        }

        Task next = new Task();
        next.player = player;
        next.connection = player.connection;
        next.previous = selected(player);
        next.item = player.inventoryMenu.getSlot(slot)
            .getItem()
            .getItem();
        if (slot >= 36 && slot < 45) {
            next.used = slot - 36;
        } else {
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried()
                .isEmpty()) {
                return false;
            }
            next.used = next.previous;
            next.swappedFrom = slot;
            next.displaced = player.getInventory()
                .getItem(next.used)
                .getItem();
            swap(player, slot, next.used);
        }
        select(player, next.used);
        task = next;
        return true;
    }

    /**
     * The inventory menu slot holding the item: hotbar first. A name that says which kind, such as a potion's, is
     * matched exactly, or a splash of healing could turn into one of harming; a bare name takes any stack of the item.
     */
    private static int find(LocalPlayer player, String id, ItemStack wanted) {
        int[] order = new int[37];
        for (int i = 0; i < 9; i++) {
            order[i] = 36 + i;
        }
        for (int i = 0; i < 27; i++) {
            order[9 + i] = 9 + i;
        }
        order[36] = 45;
        boolean anyKind = id.indexOf('[') < 0 && id.indexOf('{') < 0;
        for (boolean exact : new boolean[] { true, false }) {
            if (!exact && !anyKind) {
                break;
            }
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
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || !player.isAlive()) {
                QUEUE.clear();
                return;
            }
            String next = QUEUE.poll();
            if (next != null) {
                start(next);
            }
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        KeyMapping use = mc.options.keyUse;
        if (mc.player != current.player) {
            KeyInjector.release(use);
            QUEUE.clear();
            if (mc.player == null || mc.player.connection != current.connection) {
                task = null;
                return;
            }
            // Another dimension, or back from the dead: put the inventory back as far as it still matches.
            current.player = mc.player;
            current.used = Math.max(0, Math.min(8, current.used));
            advance(current, Stage.SETTLING);
            return;
        }
        current.ticks++;
        switch (current.stage) {
            case READY:
                // The first tick is the one the slot was selected in. The use key is read behind the wheel, which
                // passes input through, but behind no other screen.
                if (current.ticks < 2) {
                    break;
                }
                if (selected(current.player) != current.used || current.player.getMainHandItem()
                    .getItem() != current.item || current.ticks > LONGEST_WAIT) {
                    advance(current, Stage.SETTLING);
                } else if (!current.player.isUsingItem() && (Mc.screen() == null || InputPassthrough.isActive())) {
                    // Not while something is already in use, such as a raised shield: the press would do nothing.
                    KeyInjector.press(use);
                    advance(current, Stage.PRESSED);
                }
                break;
            case PRESSED:
                if (!usingWanted(current)) {
                    // Nothing to hold. The game may have gone on to the off hand, which was not asked for.
                    KeyInjector.release(use);
                    advance(current, Stage.SETTLING);
                } else if (heldOpenEnded(current.player)) {
                    // Left in hand, for the player to draw or raise.
                    KeyInjector.release(use);
                    task = null;
                } else {
                    KeyInjector.hold(use);
                    advance(current, Stage.HOLDING);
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

    private static boolean usingWanted(Task current) {
        return current.player.isUsingItem() && current.player.getUsedItemHand() == InteractionHand.MAIN_HAND
            && current.player.getUseItem()
                .getItem() == current.item;
    }

    /** A bow or a shield, and a crossbow being loaded, which before 26.1 counts down but does not end by itself. */
    private static boolean heldOpenEnded(LocalPlayer player) {
        return player.getUseItemRemainingTicks() > LONGEST_USE || player.getUseItem()
            .getItem() instanceof CrossbowItem;
    }

    private static void advance(Task current, Stage stage) {
        current.stage = stage;
        current.ticks = 0;
    }

    private static void restore(Task current) {
        LocalPlayer player = current.player;
        if (!player.isAlive()) {
            return;
        }
        if (current.swappedFrom >= 0) {
            // Another container has its own slot numbers: wait until it is shut.
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried()
                .isEmpty()) {
                return;
            }
            // Only while what was moved out of the way is still where it went: after a death it may be gone.
            if (player.inventoryMenu.getSlot(current.swappedFrom)
                .getItem()
                .getItem() == current.displaced) {
                swap(player, current.swappedFrom, current.used);
            }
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
