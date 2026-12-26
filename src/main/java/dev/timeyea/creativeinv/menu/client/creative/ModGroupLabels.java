package dev.timeyea.creativeinv.menu.client.creative;

import org.jetbrains.annotations.Nullable;

/** Chooses the human-readable label for a mod group in the creative sidebar. */
public final class ModGroupLabels {
    private ModGroupLabels() {
    }

    /**
     * A mod with a single creative tab can use that tab's localized title. Mods that split their
     * items across several tabs keep their static mods.toml display name because there is no
     * reliable single localized mod-level title.
     */
    public static boolean preferTabName(int tabCount, @Nullable String localizedTabName) {
        return tabCount == 1 && localizedTabName != null && !localizedTabName.isBlank();
    }

    /** Fallback chain for mods whose tab title is not used: mods.toml display name, then namespace. */
    public static String fallbackName(String namespace, @Nullable String modDisplayName) {
        return modDisplayName == null || modDisplayName.isBlank() ? namespace : modDisplayName;
    }
}
