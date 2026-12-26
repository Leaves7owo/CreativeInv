package dev.timeyea.creativeinv.core.theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure, UI-independent classification and presentation order of the built-in
 * themes. {@link #ordered()} is the single order source for arrow cycling and
 * the theme picker: Classic Dark first in the dark group; Classic Gray first in
 * the light group, then the rest of the light group, then the dark group.
 * Light/dark are browsing groups only; the chosen theme remains
 * the single persisted state.
 */
public final class ThemeGroups {
    private static final List<ThemePreset> LIGHT;
    private static final List<ThemePreset> DARK;
    private static final List<ThemePreset> ORDERED;
    private static final List<String> IDS;

    static {
        List<ThemePreset> light = new ArrayList<>();
        light.add(ThemePreset.VANILLA);
        List<ThemePreset> dark = new ArrayList<>();
        for (ThemePreset preset : ThemePreset.values()) {
            if (preset == ThemePreset.VANILLA || preset == ThemePreset.CLASSIC_DARK) {
                continue;
            }
            (isLight(preset) ? light : dark).add(preset);
        }
        dark.add(0, ThemePreset.CLASSIC_DARK);
        LIGHT = List.copyOf(light);
        DARK = List.copyOf(dark);
        List<ThemePreset> ordered = new ArrayList<>(LIGHT);
        ordered.addAll(DARK);
        ORDERED = List.copyOf(ordered);
        List<String> ids = new ArrayList<>();
        for (ThemePreset preset : ORDERED) {
            ids.add(preset.id());
        }
        IDS = List.copyOf(ids);
    }

    private ThemeGroups() {
    }

    public static boolean isLight(ThemePreset preset) {
        return Colors.luminance(preset.palette(Palette.DEFAULT_ACCENT).bg()) > 0.5F;
    }

    /** Light themes; Classic Gray is always first. */
    public static List<ThemePreset> light() {
        return LIGHT;
    }

    /** Dark themes in built-in order; Classic Dark is always first. */
    public static List<ThemePreset> dark() {
        return DARK;
    }

    /** Cycle order: Classic Gray, remaining light themes, then dark themes. */
    public static List<ThemePreset> ordered() {
        return ORDERED;
    }

    /** Ids in {@link #ordered()} order, for config cycling and validation. */
    public static List<String> ids() {
        return IDS;
    }
}
