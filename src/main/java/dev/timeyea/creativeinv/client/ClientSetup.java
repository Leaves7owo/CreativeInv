package dev.timeyea.creativeinv.client;

import dev.timeyea.creativeinv.menu.client.creative.CreativeConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeGroupsConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeInventoryScreen;
import dev.timeyea.creativeinv.menu.client.creative.search.SearchEngine;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Client-only startup: load config, apply the saved theme, register the Mods-list config button. */
public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init() {
        CreativeConfig.load();
        CreativeGroupsConfig.load();
        CreativeConfig.applyTheme();
        SearchEngine.prewarm();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            CreativeConfig.flush();
            CreativeGroupsConfig.flush();
        }, "creativeinv-config-flush"));
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientSetup::onRegisterReloadListeners);
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(CreativeConfigScreen::new));
    }

    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            CreativeConfig.flush();
            CreativeGroupsConfig.flush();
            SearchEngine.invalidate();
            UiDraw.clearTextCache();
            CreativeInventoryScreen.invalidateSidebarCache();
        });
    }
}
