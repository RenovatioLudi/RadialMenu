package gtnhqol.radialmenu.forge;

import gtnhqol.radialmenu.Platform;
import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.RadialClient;
import gtnhqol.radialmenu.client.command.CommandRadialMenu;
import gtnhqol.radialmenu.client.gui.GuiModConfig;
import gtnhqol.radialmenu.client.input.WheelKeyBindings;
import gtnhqol.radialmenu.client.script.ChatCapture;
import gtnhqol.radialmenu.core.action.Modifiers;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(RadialMenu.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {

        static void init(IEventBus modBus) {
            RadialClient.init(FMLPaths.GAMEDIR.get());

            Platform.keyEvent = key -> ForgeHooksClient.onKeyInput(key, 0, 1, 0);
            Platform.modifierDown = binding -> binding.getKeyModifier() == KeyModifier.NONE
                    || binding.getKeyModifier().isActive(null);
            Platform.modifierOf = binding -> {
                KeyModifier modifier = binding.getKeyModifier();
                return Modifiers.of(modifier == KeyModifier.SHIFT, modifier == KeyModifier.CONTROL,
                        modifier == KeyModifier.ALT);
            };

            modBus.addListener((RegisterKeyMappingsEvent e) -> {
                for (KeyMapping binding : WheelKeyBindings.create()) {
                    e.register(binding);
                }
            });
            modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(RadialClient::onStarted));
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new GuiModConfig(parent)));

            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, (TickEvent.ClientTickEvent e) -> {
                RadialClient.beforeTickHandlers();
            });
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.START) RadialClient.afterStartHandlers();
                else RadialClient.afterEndHandlers();
            });

            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientChatReceivedEvent e) -> {
                if (!(e instanceof ClientChatReceivedEvent.System system && system.isOverlay())) {
                    ChatCapture.add(e.getMessage().getString());
                }
            });
            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                    e.getDispatcher().register(CommandRadialMenu.command()));
        }
    }
}
