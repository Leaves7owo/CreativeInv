package dev.timeyea.creativeinv.core.config;

import dev.timeyea.creativeinv.core.screen.slot.Layout;
import dev.timeyea.creativeinv.core.screen.slot.Style;

/**
 * Core display configuration. Only the settings read by the theme and render layers remain;
 * the defaults describe the classic gray theme with inset-bevel slots.
 */
public class CoreConfig {
    public String layout = "OVERHAUL";
    public String style = "MODERN";
    /** Built-in theme preset id (see {@code ThemePreset}). Defaults to Classic Gray. */
    public String theme = "vanilla";
    /** Item-well style id (see {@code GridStyle}): solid, checker, card or bevel (default). */
    public String gridStyle = "bevel";
    /**
     * Surface pattern id (see {@code SurfaceTexture}): auto (default, follows
     * {@code ThemeTextureDefaults}), none, paper, fine_paper, stone, canvas,
     * leather, plaster or micro.
     */
    public String surfaceTexture = "auto";
    public String skin = "DARK";
    public String accent = "#8A1C1C";
    public int radius = 3;
    public boolean smoothCorners = false;
    public double motion = 1.0;
    public boolean headingFont = true;
    public String pixelFont = "pixeloid";
    public boolean transitions = true;
    public boolean uiSounds = true;
    public boolean toasts = true;
    public boolean blurInGame = true;
    public boolean translucentPanels = true;

    public Layout layout() {
        return Layout.parse(this.layout, Layout.OVERHAUL);
    }

    public Style style() {
        return Style.parse(this.style, Style.MODERN);
    }
}
