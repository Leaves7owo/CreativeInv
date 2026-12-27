package dev.timeyea.creativeinv.client;

import dev.timeyea.creativeinv.menu.client.creative.CreativeConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeGroupsConfig;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/** Client-only startup: load config, apply the saved theme, register the Mods-list config button. */
public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init() {
        CreativeConfig.load();
        CreativeGroupsConfig.load();
        CreativeConfig.applyTheme();
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(CreativeConfigScreen::new));
    }
}
