package gtnhqol.radialmenu.client.action;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
//#if <=1.20.1
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.SoundOptionsScreen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.client.gui.screens.controls.ControlsScreen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import gtnhqol.radialmenu.client.extra.GearSwap;
import gtnhqol.radialmenu.client.extra.ItemUse;
import gtnhqol.radialmenu.core.action.ActionSpec;
import gtnhqol.radialmenu.core.action.ExtraActions;
import gtnhqol.radialmenu.core.action.Placeholders;
import gtnhqol.radialmenu.legacy.Mc;

/** Runs the actions this port adds; see {@link ExtraActions}. */
public final class ExtraActionExecutor implements IActionExecutor {

    @Override
    public String typeId() {
        return ExtraActions.EXTRA;
    }

    @Override
    public boolean execute(ActionSpec spec) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        switch (spec.getString(ExtraActions.PARAM_KIND, ExtraActions.CLIPBOARD)) {
            case ExtraActions.CLIPBOARD:
                return copy(spec, player);
            case ExtraActions.CHAT_DRAFT:
                return draft(spec, player);
            case ExtraActions.OPEN_SCREEN:
                return open(spec.getString(ExtraActions.PARAM_SCREEN, "options"), player);
            case ExtraActions.USE_ITEM:
                return ItemUse.start(spec.getString(ExtraActions.PARAM_ITEM, ""));
            case ExtraActions.EQUIP_SET:
                return GearSwap.equip(spec.getString(ExtraActions.PARAM_GEAR, ""));
            default:
                return false;
        }
    }

    private static boolean copy(ActionSpec spec, LocalPlayer player) {
        String text = Placeholders.apply(spec.getString(ExtraActions.PARAM_TEXT, ""), ChatSender.context(player));
        if (text.isEmpty()) {
            return false;
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
        Mc.overlay(Component.translatable("radialmenu.extra.copied"));
        return true;
    }

    /** Opens chat with the line typed and not sent. A space at the end is kept, so the player can carry on. */
    private static boolean draft(ActionSpec spec, LocalPlayer player) {
        // Filtered like a sent line: the player only has to press Enter.
        String text = ChatSender.typeable(
            Placeholders.apply(spec.getString(ExtraActions.PARAM_DRAFT, ""), ChatSender.context(player)));
        //#if <=1.21.1
        Mc.open(new ChatScreen(text));
        //#else
        Mc.open(new ChatScreen(text, false));
        //#endif
        return true;
    }

    private static boolean open(String name, LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        Screen screen;
        switch (name) {
            case "options":
                //#if 26.1.2 26.2
                screen = new OptionsScreen(null, mc.options, true);
                //#else
                screen = new OptionsScreen(null, mc.options);
                //#endif
                break;
            case "video":
                //#if <=1.20.1
                screen = new VideoSettingsScreen(null, mc.options);
                //#else
                screen = new VideoSettingsScreen(null, mc, mc.options);
                //#endif
                break;
            case "sounds":
                screen = new SoundOptionsScreen(null, mc.options);
                break;
            case "controls":
                screen = new ControlsScreen(null, mc.options);
                break;
            case "keybinds":
                screen = new KeyBindsScreen(null, mc.options);
                break;
            case "statistics":
                screen = new StatsScreen(null, player.getStats());
                break;
            default:
                return false;
        }
        Mc.open(screen);
        return true;
    }
}
