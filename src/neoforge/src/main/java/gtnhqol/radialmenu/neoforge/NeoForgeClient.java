package gtnhqol.radialmenu.neoforge;

import gtnhqol.radialmenu.Platform;
import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.RadialClient;
import gtnhqol.radialmenu.client.command.CommandRadialMenu;
import gtnhqol.radialmenu.client.gui.GuiModConfig;
import gtnhqol.radialmenu.client.input.WheelKeyBindings;
import gtnhqol.radialmenu.client.script.ChatCapture;
import gtnhqol.radialmenu.core.action.Modifiers;
import net.minecraft.client.KeyMapping;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = RadialMenu.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient(IEventBus modBus, ModContainer container) {
        RadialClient.init(FMLPaths.GAMEDIR.get());

        //#if <=1.21.1
        Platform.keyEvent = key -> ClientHooks.onKeyInput(key, 0, 1, 0);
        //#elif <=26.3
        Platform.keyEvent = key -> ClientHooks.onKeyInput(new KeyEvent(key, 0, 0), 1);
        //#else
        Platform.keyEvent = key -> ClientHooks.onKeyInput(new KeyEvent(key, 0, 0, false), 1);
        //#endif
        Platform.modifierDown = binding -> binding.getKeyModifier() == KeyModifier.NONE
            || binding.getKeyModifier().isActive(null);
        Platform.modifierOf = binding -> {
            KeyModifier modifier = binding.getKeyModifier();
            //#if <=1.21.1
            boolean control = modifier == KeyModifier.CONTROL;
            //#else
            boolean control = modifier == KeyModifier.CONTROL || modifier == KeyModifier.CONTROL_OR_COMMAND;
            //#endif
            return Modifiers.of(modifier == KeyModifier.SHIFT, control, modifier == KeyModifier.ALT);
        };

        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            //#if >1.21.1
            e.registerCategory(WheelKeyBindings.CATEGORY);
            //#endif
            for (KeyMapping binding : WheelKeyBindings.create()) {
                e.register(binding);
            }
        });
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(RadialClient::onStarted));
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new GuiModConfig(parent));

        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH,
                (ClientTickEvent.Pre e) -> RadialClient.beforeTickHandlers());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,
                (ClientTickEvent.Pre e) -> RadialClient.afterStartHandlers());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH,
                (ClientTickEvent.Post e) -> RadialClient.beforeTickHandlers());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,
                (ClientTickEvent.Post e) -> RadialClient.afterEndHandlers());

        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientChatReceivedEvent e) -> {
            if (!(e instanceof ClientChatReceivedEvent.System system && system.isOverlay())) {
                ChatCapture.add(e.getMessage().getString());
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                e.getDispatcher().register(CommandRadialMenu.command()));
    }
}
