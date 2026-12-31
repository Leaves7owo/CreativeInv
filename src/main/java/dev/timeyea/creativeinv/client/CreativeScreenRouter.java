package dev.timeyea.creativeinv.client;

import dev.timeyea.creativeinv.core.CreativeAccess;
import dev.timeyea.creativeinv.menu.client.creative.CreativeConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeInventoryScreen;
import javax.annotation.Nullable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/**
 * Single routing point deciding which screen actually opens when the vanilla creative
 * inventory is requested. The event hook only forwards to this class; the policy
 * ({@link CreativeScreenPolicy}) and the persistence ({@link CreativeConfig}) stay
 * independent, so adding another screen mode only touches this class and the policy.
 */
public final class CreativeScreenRouter {
    private CreativeScreenRouter() {
    }

    /**
     * Returns the screen to open for {@code requested}: the CreativeInv screen when the user
     * chose it and the player is in creative mode, otherwise the requested screen as-is.
     */
    @Nullable
    public static Screen resolve(@Nullable Screen requested) {
        if (requested == null || requested instanceof CreativeInventoryScreen) {
            return requested;
        }
        if (!(requested instanceof CreativeModeInventoryScreen)) {
            return requested;
        }
        if (!CreativeConfig.useCreativeInvScreen()) {
            return requested;
        }
        if (!CreativeAccess.probe()) {
            return requested;
        }
        Screen replacement = CreativeInventoryScreen.replacing(requested);
        return replacement != null ? replacement : requested;
    }
}
