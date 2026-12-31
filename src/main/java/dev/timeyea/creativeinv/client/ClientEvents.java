package dev.timeyea.creativeinv.client;

import dev.timeyea.creativeinv.CreativeInv;
import dev.timeyea.creativeinv.menu.client.creative.CreativeConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeGroupsConfig;
import dev.timeyea.creativeinv.menu.client.creative.search.SearchEngine;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client hook: forward screen requests to the creative screen router. */
@Mod.EventBusSubscriber(modid = CreativeInv.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen requested = event.getNewScreen();
        Screen resolved = CreativeScreenRouter.resolve(requested);
        if (resolved != null && resolved != requested) {
            event.setNewScreen(resolved);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SearchEngine.invalidate();
        CreativeConfig.flush();
        CreativeGroupsConfig.flush();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            CreativeConfig.tick();
            CreativeGroupsConfig.tick();
        }
    }
}
