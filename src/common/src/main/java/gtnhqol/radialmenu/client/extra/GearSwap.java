package gtnhqol.radialmenu.client.extra;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
//#if <=1.21.1
import net.minecraft.world.inventory.ClickType;
//#else
import net.minecraft.world.inventory.ContainerInput;
//#endif
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import gtnhqol.radialmenu.client.icon.GameItems;
import gtnhqol.radialmenu.core.action.GearSet;
import gtnhqol.radialmenu.legacy.Mc;

/**
 * Saves what the player is wearing and puts a saved set back on, with the same inventory clicks a player would make,
 * so a server needs nothing installed.
 */
public final class GearSwap {

    private GearSwap() {}

    private static GearSet.Piece piece(ItemStack stack) {
        return stack.isEmpty() ? GearSet.NOTHING
            : new GearSet.Piece(GameItems.idOf(stack), GameItems.detailOf(stack));
    }

    /** @return the worn set as it is stored, or an empty string with nothing worn or no world */
    public static String saveWorn() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return "";
        }
        GearSet.Piece[] worn = new GearSet.Piece[GearSet.SLOTS.length];
        for (int i = 0; i < worn.length; i++) {
            worn[i] = piece(
                player.inventoryMenu.getSlot(GearSet.SLOTS[i])
                    .getItem());
        }
        return GearSet.format(worn);
    }

    public static boolean equip(String saved) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || GearSet.count(saved) == 0 || player.isSpectator()) {
            return false;
        }
        InventoryMenu menu = player.inventoryMenu;
        // With a container open the slot numbers mean something else, and a stack on the cursor would be swapped in.
        if (player.containerMenu != menu || !menu.getCarried()
            .isEmpty()) {
            return false;
        }

        GearSet.Piece[] slots = new GearSet.Piece[menu.slots.size()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = piece(menu.getSlot(i)
                .getItem());
        }
        GearSet.Plan plan = GearSet.plan(GearSet.parse(saved), slots);
        for (GearSet.Move move : plan.moves) {
            click(player, move.from);
            click(player, move.to);
            // Puts down whatever came off, or takes the piece back if the slot would not have it.
            click(player, move.from);
        }

        if (!plan.missing.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (GearSet.Piece missing : plan.missing) {
                ItemStack stack = GameItems.stack(missing.id, 0);
                names.add(stack.isEmpty() ? missing.id : GameItems.label(stack));
            }
            Mc.overlay(Component.translatable("radialmenu.extra.missing", String.join(", ", names)));
        }
        return true;
    }

    private static void click(LocalPlayer player, int slot) {
        Minecraft mc = Minecraft.getInstance();
        //#if <=1.21.1
        mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, slot, 0, ClickType.PICKUP, player);
        //#else
        mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, 0, ContainerInput.PICKUP, player);
        //#endif
    }
}
