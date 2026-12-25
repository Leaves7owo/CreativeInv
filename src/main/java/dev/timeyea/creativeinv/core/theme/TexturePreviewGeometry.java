package dev.timeyea.creativeinv.core.theme;

/**
 * Pure geometry for the theme-texture picker previews. Previews are always
 * composed of whole pattern tiles at integer scales, so a preview never crops,
 * stretches or resamples a tile at a fractional ratio.
 */
public final class TexturePreviewGeometry {
    /** Scale used for the small preview inside an option row. */
    public static final int ROW_PREVIEW_SCALE = 1;
    /** Two complete 32x32 tiles side by side. */
    public static final int ROW_PREVIEW_WIDTH = ProceduralTextures.PANEL_SIZE * 2;
    public static final int ROW_PREVIEW_HEIGHT = ProceduralTextures.PANEL_SIZE;
    /** Scale used for the larger detail preview above the texture list. */
    public static final int DETAIL_SCALE = 2;
    public static final int DETAIL_COLUMNS = 3;

    private TexturePreviewGeometry() {
    }

    public static int detailHeight() {
        return ProceduralTextures.PANEL_SIZE * DETAIL_SCALE;
    }

    /**
     * Largest whole-tile detail preview that fits {@code availableWidth}, capped
     * at {@link #DETAIL_COLUMNS} tiles. Returns 0 when not even one tile fits.
     */
    public static int detailWidth(int availableWidth) {
        int tile = ProceduralTextures.PANEL_SIZE * DETAIL_SCALE;
        int columns = Math.min(DETAIL_COLUMNS, Math.max(0, availableWidth) / tile);
        return columns * tile;
    }
}
