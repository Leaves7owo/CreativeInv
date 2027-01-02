package dev.timeyea.creativeinv.menu.client.creative;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.timeyea.creativeinv.client.CreativeScreenPolicy;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.SurfaceTexture;
import dev.timeyea.creativeinv.core.theme.ThemeGroups;
import dev.timeyea.creativeinv.core.theme.ThemePreset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure JSON parsing/serialisation for {@link CreativeConfig}. Kept free of loader-dependent
 * statics (no {@code FMLPaths}) so the tolerant field parsing can be unit tested.
 */
final class CreativeConfigCodec {
    static final int SCHEMA = 1;
    static final String THEME_DEFAULT = ThemePreset.VANILLA.id();
    static final String THEME_LEGACY = ThemePreset.CLASSIC_DARK.id();
    static final String GRID_DEFAULT = GridStyle.BEVEL.id();
    static final String SURFACE_DEFAULT = SurfaceTexture.AUTO.id();
    static final String PANEL_DEFAULT = "auto";
    static final String SCREEN_DEFAULT = CreativeScreenPolicy.CREATIVEINV;
    static final List<String> PANEL_SIZES = List.of(PANEL_DEFAULT, "medium", "small");

    /**
     * Result of parsing one config object. {@link #futureSchema()} is true when the file was
     * written by a newer build; {@link #needsRewrite()} asks the caller to write the file back
     * (schema upgrade, legacy names, legacy grid style or merged old field).
     */
    record Parsed(
            List<String> tabOrder,
            List<String> modOrder,
            String theme,
            String gridStyle,
            String surfaceTexture,
            boolean sidebarCollapsed,
            int sidebarWidth,
            int cellSize,
            String panelSize,
            int panelCols,
            int panelRows,
            String screenMode,
            boolean futureSchema,
            boolean needsRewrite) {
    }

    private CreativeConfigCodec() {
    }

    static Parsed parse(JsonObject obj) {
        boolean migrated = false;
        int schema = intOr(obj, "schema", 0);
        boolean futureSchema = schema > SCHEMA;
        if (schema < SCHEMA) {
            migrated = true;
        }

        List<String> tabOrder = List.of();
        if (obj.has("creativeTabOrder") && obj.get("creativeTabOrder").isJsonArray()) {
            tabOrder = List.copyOf(strings(obj.getAsJsonArray("creativeTabOrder")));
        }
        List<String> modOrder = List.of();
        if (obj.has("modOrder") && obj.get("modOrder").isJsonArray()) {
            modOrder = ModOrder.normalize(strings(obj.getAsJsonArray("modOrder")));
        }
        if (obj.has("otherModOrder") && obj.get("otherModOrder").isJsonArray()) {
            // The old two-zone sidebar was pinned groups followed by the other-mods bucket.
            List<String> merged = new ArrayList<>(modOrder);
            merged.addAll(strings(obj.getAsJsonArray("otherModOrder")));
            modOrder = ModOrder.normalize(merged);
            migrated = true;
        }

        String theme = THEME_DEFAULT;
        boolean legacyNames = false;
        String rawTheme = stringOr(obj, "theme", null);
        if (rawTheme != null) {
            String legacyTheme = rawTheme.trim().toLowerCase(Locale.ROOT);
            legacyNames = "slate".equals(legacyTheme) || "graphite".equals(legacyTheme);
            theme = normalizeTheme(rawTheme);
        }

        String gridStyle = GRID_DEFAULT;
        boolean legacyGrid = false;
        String rawGrid = stringOr(obj, "gridStyle", null);
        if (rawGrid != null) {
            legacyGrid = "theme".equalsIgnoreCase(rawGrid.trim());
            gridStyle = legacyGrid ? GridStyle.fromLegacy(rawGrid, theme).id() : normalizeGridStyle(rawGrid);
        }

        String surfaceTexture = SURFACE_DEFAULT;
        String rawSurface = stringOr(obj, "surfaceTexture", null);
        if (rawSurface != null) {
            surfaceTexture = SurfaceTexture.normalize(rawSurface);
        }

        boolean sidebarCollapsed = boolOr(obj, "sidebarCollapsed", false);
        int sidebarWidth = CreativeLayout.normalizeSidebarWidth(
                intOr(obj, "sidebarWidth", CreativeLayout.SIDE_WIDTH_AUTO));
        int cellSize = normalizeCell(intOr(obj, "cellSize", CreativeLayout.CELL_DEFAULT));

        String panelSize = PANEL_DEFAULT;
        String rawPanel = stringOr(obj, "panelSize", null);
        if (rawPanel != null) {
            panelSize = normalizePanelSize(rawPanel);
        }
        int panelCols = CreativeLayout.normalizePanelCols(
                intOr(obj, "panelCols", CreativeLayout.PANEL_COLS_AUTO));
        int panelRows = CreativeLayout.normalizePanelRows(
                intOr(obj, "panelRows", CreativeLayout.PANEL_ROWS_AUTO));
        // Legacy panel presets only capped the automatic grid. Convert them to the matching
        // explicit quick preset so old configs keep their look and the preset row stays in sync.
        boolean legacyPanel = false;
        if (panelCols == CreativeLayout.PANEL_COLS_AUTO && panelRows == CreativeLayout.PANEL_ROWS_AUTO) {
            if (CreativeLayout.PANEL_MEDIUM.equals(panelSize)) {
                panelCols = 16;
                panelRows = 9;
                panelSize = PANEL_DEFAULT;
                legacyPanel = true;
            } else if (CreativeLayout.PANEL_SMALL.equals(panelSize)) {
                panelCols = 12;
                panelRows = 8;
                panelSize = PANEL_DEFAULT;
                legacyPanel = true;
            }
        }

        String screenMode = SCREEN_DEFAULT;
        String rawScreen = stringOr(obj, "screenMode", null);
        if (rawScreen != null) {
            legacyNames |= "slate".equalsIgnoreCase(rawScreen.trim());
            screenMode = CreativeScreenPolicy.normalize(rawScreen);
        }

        boolean needsRewrite = migrated || legacyGrid || legacyNames || legacyPanel;
        return new Parsed(tabOrder, modOrder, theme, gridStyle, surfaceTexture, sidebarCollapsed, sidebarWidth,
                cellSize, panelSize, panelCols, panelRows, screenMode, futureSchema, needsRewrite);
    }

    static JsonObject toJson(
            List<String> tabOrder,
            List<String> modOrder,
            String theme,
            String gridStyle,
            String surfaceTexture,
            boolean sidebarCollapsed,
            int sidebarWidth,
            int cellSize,
            String panelSize,
            int panelCols,
            int panelRows,
            String screenMode) {
        JsonObject obj = new JsonObject();
        obj.addProperty("schema", SCHEMA);
        obj.addProperty("theme", theme);
        obj.addProperty("gridStyle", gridStyle);
        obj.addProperty("surfaceTexture", surfaceTexture);
        JsonArray tabs = new JsonArray();
        tabOrder.forEach(tabs::add);
        obj.add("creativeTabOrder", tabs);
        JsonArray mods = new JsonArray();
        modOrder.forEach(mods::add);
        obj.add("modOrder", mods);
        obj.addProperty("sidebarCollapsed", sidebarCollapsed);
        obj.addProperty("sidebarWidth", sidebarWidth);
        obj.addProperty("cellSize", cellSize);
        obj.addProperty("panelSize", panelSize);
        obj.addProperty("panelCols", panelCols);
        obj.addProperty("panelRows", panelRows);
        obj.addProperty("screenMode", screenMode);
        return obj;
    }

    static String normalizeTheme(String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if ("slate".equals(lower) || "graphite".equals(lower)) {
                return THEME_LEGACY;
            }
            if (ThemeGroups.ids().contains(lower)) {
                return lower;
            }
        }
        return THEME_DEFAULT;
    }

    static String normalizeGridStyle(String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if (GridStyle.ids().contains(lower)) {
                return lower;
            }
        }
        return GRID_DEFAULT;
    }

    static String normalizePanelSize(String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if (PANEL_SIZES.contains(lower)) {
                return lower;
            }
        }
        return PANEL_DEFAULT;
    }

    static int normalizeCell(int value) {
        return Math.max(CreativeLayout.CELL_MIN, Math.min(CreativeLayout.CELL_MAX, value));
    }

    private static List<String> strings(JsonArray array) {
        List<String> out = new ArrayList<>();
        for (JsonElement element : array) {
            if (isString(element)) {
                out.add(element.getAsString());
            }
        }
        return out;
    }

    private static boolean isString(JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString();
    }

    private static String stringOr(JsonObject obj, String key, String fallback) {
        JsonElement element = obj.get(key);
        return isString(element) ? element.getAsString() : fallback;
    }

    private static boolean boolOr(JsonObject obj, String key, boolean fallback) {
        JsonElement element = obj.get(key);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()
                ? element.getAsBoolean() : fallback;
    }

    private static int intOr(JsonObject obj, String key, int fallback) {
        JsonElement element = obj.get(key);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            try {
                return element.getAsInt();
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }
}
