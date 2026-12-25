package dev.timeyea.creativeinv.compat;

import net.minecraftforge.fml.ModList;

/** Small compatibility helpers used by the custom creative screen. */
public final class ForgeCompat {
    private ForgeCompat() {
    }

    public static String modName(String namespace) {
        return ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    // The previous UI suppressed vanilla tooltips/backgrounds through restyle mixins. This mod does not
    // ship those mixins, so the calls in the creative screen are harmless no-ops here.
    public static void beginOwnTooltip() {
    }

    public static void endOwnTooltip() {
    }

    public static void ownBackground() {
    }
}
