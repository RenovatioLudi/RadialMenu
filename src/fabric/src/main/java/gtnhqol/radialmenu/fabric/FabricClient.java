package gtnhqol.radialmenu.fabric;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.client.RadialClient;
import gtnhqol.radialmenu.client.command.CommandRadialMenu;
import gtnhqol.radialmenu.client.input.WheelKeyBindings;
import gtnhqol.radialmenu.client.script.ChatCapture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if <=1.21.1
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#else
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//#endif
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
//#if <=1.20.1
import net.minecraft.resources.ResourceLocation;
//#elif <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        RadialClient.init(FabricLoader.getInstance().getGameDir());

        //#if >1.21.1
        KeyMapping.Category.register(WheelKeyBindings.CATEGORY.id());
        //#endif
        for (KeyMapping binding : WheelKeyBindings.create()) {
            //#if <=1.21.1
            KeyBindingHelper.registerKeyBinding(binding);
            //#else
            KeyMappingHelper.registerKeyMapping(binding);
            //#endif
        }

        //#if <=1.20.1
        ResourceLocation first = new ResourceLocation(RadialMenu.MODID, "first");
        ResourceLocation last = new ResourceLocation(RadialMenu.MODID, "last");
        //#elif <=1.21.1
        ResourceLocation first = ResourceLocation.fromNamespaceAndPath(RadialMenu.MODID, "first");
        ResourceLocation last = ResourceLocation.fromNamespaceAndPath(RadialMenu.MODID, "last");
        //#else
        Identifier first = Identifier.fromNamespaceAndPath(RadialMenu.MODID, "first");
        Identifier last = Identifier.fromNamespaceAndPath(RadialMenu.MODID, "last");
        //#endif
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, last);
        ClientTickEvents.START_CLIENT_TICK.register(first, mc -> RadialClient.beforeTickHandlers());
        ClientTickEvents.START_CLIENT_TICK.register(last, mc -> RadialClient.afterStartHandlers());
        ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, last);
        ClientTickEvents.END_CLIENT_TICK.register(first, mc -> RadialClient.beforeTickHandlers());
        ClientTickEvents.END_CLIENT_TICK.register(last, mc -> RadialClient.afterEndHandlers());

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> RadialClient.onStarted());

        ClientReceiveMessageEvents.CHAT.register(
                (message, signed, sender, params, time) -> ChatCapture.add(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) ChatCapture.add(message.getString());
        });

        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registry) -> dispatcher.register(CommandRadialMenu.command()));
    }
}
