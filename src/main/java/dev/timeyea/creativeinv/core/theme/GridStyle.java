package dev.timeyea.creativeinv.core.theme;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Item-well (slot) style for the creative item grid.
 *
 * <p>This is an independent axis from the active {@link ThemePreset}: the preset
 * supplies the colours (palette / slot layer / chrome), the grid style supplies the
 * well shape. Every value renders the same way on every theme:</p>
 * <ul>
 *    <li>{@link #SOLID} - flat wells sharing a uniform 1px separator grid;</li>
 *    <li>{@link #CHECKER} - two well colours alternating by row + column;</li>
 *    <li>{@link #CARD} - borderless rounded tiles inset 1px into each cell;</li>
 *    <li>{@link #BEVEL} - classic inset bevel (dark top/left, light bottom/right).</li>
 * </ul>
 */
public enum GridStyle {
    SOLID("solid"),
    CHECKER("checker"),
    CARD("card"),
    BEVEL("bevel");

    private static final List<String> IDS = buildIds();
    private final String id;

    GridStyle(String id) {
        this.id = id;
    }

    private static List<String> buildIds() {
        List<String> ids = new ArrayList<>();
        for (GridStyle style : values()) {
            ids.add(style.id);
        }
        return List.copyOf(ids);
    }

    public String id() {
        return this.id;
    }

    public static List<String> ids() {
        return IDS;
    }

    public static String normalize(@Nullable String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if (IDS.contains(lower)) {
                return lower;
            }
        }
        return SOLID.id;
    }

    public static GridStyle byId(@Nullable String id) {
        String normalized = normalize(id);
        for (GridStyle style : values()) {
            if (style.id.equals(normalized)) {
                return style;
            }
        }
        return SOLID;
    }

    /**
     * Maps a stored grid style id to the effective style. The retired "theme" meta value
     * (which followed the preset default) is translated into an explicit style so old
     * configs keep their look: Vanilla Classic used the bevel, every other theme solid.
     */
    public static GridStyle fromLegacy(@Nullable String id, @Nullable String themeId) {
        if (id != null && "theme".equalsIgnoreCase(id.trim())) {
            // Compare the raw legacy id: missing/unknown themes historically fell
            // back to the dark (solid) look, not the new Classic Gray default.
            String legacyTheme = themeId == null ? "" : themeId.trim();
            return ThemePreset.VANILLA.id().equalsIgnoreCase(legacyTheme) ? BEVEL : SOLID;
        }
        return byId(id);
    }
}
