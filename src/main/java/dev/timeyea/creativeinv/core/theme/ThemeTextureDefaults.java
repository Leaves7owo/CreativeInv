package dev.timeyea.creativeinv.core.theme;

/**
 * Recommendation table for the {@code auto} surface-texture setting. This keeps
 * the pattern choice out of {@link ThemePreset}: a theme still works with every
 * pattern, this table only records which pattern looks best as the default for
 * each built-in theme.
 */
public final class ThemeTextureDefaults {
    private ThemeTextureDefaults() {
    }

    /** Pattern used when the client config selects {@code auto}. */
    public static SurfaceTexture recommend(ThemePreset preset) {
        return switch (preset) {
            case PARCHMENT -> SurfaceTexture.PAPER;
            case INK -> SurfaceTexture.FINE_PAPER;
            case VANILLA, CLASSIC_DARK -> SurfaceTexture.STONE;
            default -> SurfaceTexture.NONE;
        };
    }

    /** Resolves a configured pattern to the concrete pattern that should be drawn. */
    public static SurfaceTexture resolve(SurfaceTexture requested, ThemePreset preset) {
        return requested == SurfaceTexture.AUTO ? recommend(preset) : requested;
    }
}
