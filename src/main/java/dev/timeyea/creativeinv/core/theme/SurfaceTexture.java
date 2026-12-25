package dev.timeyea.creativeinv.core.theme;

import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Surface pattern layer, selected independently of the theme preset. The preset
 * supplies the colours (and a recommended pattern through
 * {@link ThemeTextureDefaults}), while this axis selects which pattern is drawn:
 * auto (use the theme recommendation), none, paper, fine paper, stone, canvas,
 * leather, plaster or micro grain.
 *
 * <p>{@link #AUTO} is a configuration value only; it is resolved to a concrete
 * pattern before rendering and never reaches {@link ProceduralTextures}.</p>
 */
public enum SurfaceTexture {
    NONE("none"),
    PAPER("paper"),
    FINE_PAPER("fine_paper"),
    STONE("stone"),
    AUTO("auto"),
    CANVAS("canvas"),
    LEATHER("leather"),
    PLASTER("plaster"),
    MICRO("micro");

    /** Order used by the cycle controls and the client config file. */
    private static final List<String> CONFIG_IDS = List.of(
            "auto", "none", "paper", "fine_paper", "stone", "canvas", "leather", "plaster", "micro");
    private final String id;

    SurfaceTexture(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public boolean textured() {
        return switch (this) {
            case NONE, AUTO -> false;
            default -> true;
        };
    }

    public static List<String> ids() {
        return CONFIG_IDS;
    }

    public static String normalize(@Nullable String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if (CONFIG_IDS.contains(lower)) {
                return lower;
            }
        }
        return AUTO.id();
    }

    public static SurfaceTexture byId(@Nullable String id) {
        String normalized = normalize(id);
        for (SurfaceTexture surface : values()) {
            if (surface.id.equals(normalized)) {
                return surface;
            }
        }
        return AUTO;
    }
}
