package dev.timeyea.creativeinv.menu.client.creative;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.timeyea.creativeinv.client.CreativeScreenPolicy;
import dev.timeyea.creativeinv.core.ConfigWriter;
import dev.timeyea.creativeinv.core.JsonFiles;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Skin;
import dev.timeyea.creativeinv.core.theme.SurfaceTexture;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.theme.ThemeGroups;
import dev.timeyea.creativeinv.core.theme.ThemePreset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;

/** Tiny client config: the user's creative tab/mod order, theme and screen preferences. */
public final class CreativeConfig {
    /** Internal theme ids; also the suffixes of the translation keys used by the config screen. */
    public static final String THEME_CLASSIC_DARK = ThemePreset.CLASSIC_DARK.id();
    public static final String THEME_PORCELAIN = "porcelain";
    public static final String THEME_INK = "ink";
    public static final String THEME_ROSE = "rose";
    public static final String THEME_MIDNIGHT = "midnight";
    public static final String THEME_OBSIDIAN = "obsidian";
    public static final String THEME_JADE = "jade";
    public static final String THEME_NEON = "neon";
    public static final String THEME_WINE = "wine";
    public static final String THEME_VANILLA = "vanilla";
    public static final List<String> THEMES = ThemeGroups.ids();
    public static final String GRID_SOLID = GridStyle.SOLID.id();
    public static final String GRID_CHECKER = GridStyle.CHECKER.id();
    public static final String GRID_CARD = GridStyle.CARD.id();
    public static final String GRID_BEVEL = GridStyle.BEVEL.id();
    public static final List<String> GRID_STYLES = GridStyle.ids();
    public static final String SURFACE_AUTO = SurfaceTexture.AUTO.id();
    public static final List<String> SURFACE_TEXTURES = SurfaceTexture.ids();
    public static final String PANEL_AUTO = "auto";
    public static final String PANEL_MEDIUM = "medium";
    public static final String PANEL_SMALL = "small";
    public static final String SCREEN_CREATIVEINV = CreativeScreenPolicy.CREATIVEINV;
    public static final String SCREEN_VANILLA = CreativeScreenPolicy.VANILLA;
    public static final List<String> SCREENS = CreativeScreenPolicy.MODES;
    public static final int CELL_MIN = CreativeLayout.CELL_MIN;
    public static final int CELL_MAX = CreativeLayout.CELL_MAX;
    public static final int CELL_DEFAULT = CreativeLayout.CELL_DEFAULT;
    public static final int SIDEBAR_WIDTH_AUTO = CreativeLayout.SIDE_WIDTH_AUTO;
    public static final int SIDEBAR_WIDTH_MIN = CreativeLayout.SIDE_WIDTH_MIN;
    public static final int SIDEBAR_WIDTH_MAX = CreativeLayout.SIDE_WIDTH_MAX;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("creativeinv-client.json");
    /** Pre-rename config file; migrated to {@link #FILE} on first load and left untouched. */
    private static final Path LEGACY_FILE = FMLPaths.CONFIGDIR.get().resolve("slate-creative-client.json");
    private static List<String> tabOrder = List.of();
    private static List<String> modOrder = List.of();
    private static String theme = THEME_VANILLA;
    private static String gridStyle = GRID_BEVEL;
    private static String surfaceTexture = SURFACE_AUTO;
    private static boolean sidebarCollapsed = false;
    private static int sidebarWidth = SIDEBAR_WIDTH_AUTO;
    private static int cellSize = CELL_DEFAULT;
    private static String panelSize = PANEL_AUTO;
    private static int panelCols = CreativeLayout.PANEL_COLS_AUTO;
    private static int panelRows = CreativeLayout.PANEL_ROWS_AUTO;
    private static String screenMode = SCREEN_CREATIVEINV;
    private static final int SAVE_DELAY_TICKS = 20;
    private static volatile long editGeneration;
    private static volatile long persistedGeneration;
    private static int dirtyTicks;

    private CreativeConfig() {
    }

    public static void load() {
        ConfigWriter.awaitIdle();
        editGeneration = 0;
        persistedGeneration = 0;
        dirtyTicks = 0;
        Path source = Files.exists(FILE) ? FILE : (Files.exists(LEGACY_FILE) ? LEGACY_FILE : null);
        if (source == null) {
            return;
        }
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(source, StandardCharsets.UTF_8)).getAsJsonObject();
            CreativeConfigCodec.Parsed parsed = CreativeConfigCodec.parse(obj);
            tabOrder = parsed.tabOrder();
            modOrder = parsed.modOrder();
            theme = parsed.theme();
            gridStyle = parsed.gridStyle();
            surfaceTexture = parsed.surfaceTexture();
            sidebarCollapsed = parsed.sidebarCollapsed();
            sidebarWidth = parsed.sidebarWidth();
            cellSize = parsed.cellSize();
            panelSize = parsed.panelSize();
            panelCols = parsed.panelCols();
            panelRows = parsed.panelRows();
            screenMode = parsed.screenMode();
            if (!parsed.futureSchema() && (parsed.needsRewrite() || !FILE.equals(source))) {
                markDirty();
                flush();
            }
         } catch (Exception e) {
            ModContext.LOGGER.warn("Could not read {}", source, e);
            JsonFiles.backupCorrupt(source);
            tabOrder = List.of();
            modOrder = List.of();
            theme = THEME_VANILLA;
            gridStyle = GRID_BEVEL;
            surfaceTexture = SURFACE_AUTO;
            sidebarCollapsed = false;
            sidebarWidth = SIDEBAR_WIDTH_AUTO;
            cellSize = CELL_DEFAULT;
            panelSize = PANEL_AUTO;
            panelCols = CreativeLayout.PANEL_COLS_AUTO;
            panelRows = CreativeLayout.PANEL_ROWS_AUTO;
            screenMode = SCREEN_CREATIVEINV;
            markDirty();
        }
    }

    public static List<String> stored() {
        return tabOrder;
    }

   public static void store(List<String> order) {
        List<String> next = List.copyOf(order);
        if (!next.equals(tabOrder)) {
            tabOrder = next;
            markDirty();
        }
    }

    public static void reset() {
        store(List.of());
    }

    /** Stored flat group order; groups that are not listed follow in default order. */
    public static List<String> modOrder() {
        return modOrder;
    }

    public static void storeModOrder(List<String> order) {
        List<String> next = ModOrder.normalize(order);
        if (!next.equals(modOrder)) {
            modOrder = next;
            markDirty();
        }
    }

    /** Rewrites stored group ids after a config migration; unknown ids are dropped on resolve. */
    public static void remapModOrder(List<String> order) {
        List<String> next = ModOrder.normalize(order);
        if (!next.equals(modOrder)) {
            modOrder = next;
            markDirty();
        }
    }

    public static void resetModOrder() {
        if (!modOrder.isEmpty()) {
            modOrder = List.of();
            markDirty();
        }
    }

    public static String theme() {
        return theme;
    }

   public static void storeTheme(String id) {
        String next = normalizeTheme(id);
        if (!next.equals(theme)) {
            theme = next;
            markDirty();
        }
    }

    public static String normalizeTheme(String id) {
        return CreativeConfigCodec.normalizeTheme(id);
    }

    public static String gridStyle() {
        return gridStyle;
    }

    public static void storeGridStyle(String id) {
        String normalized = normalizeGridStyle(id);
        if (!normalized.equals(gridStyle)) {
            gridStyle = normalized;
            markDirty();
        }
    }

    public static String normalizeGridStyle(String id) {
        return CreativeConfigCodec.normalizeGridStyle(id);
    }

    public static String surfaceTexture() {
        return surfaceTexture;
    }

    public static void storeSurfaceTexture(String id) {
        String normalized = normalizeSurfaceTexture(id);
        if (!normalized.equals(surfaceTexture)) {
            surfaceTexture = normalized;
            markDirty();
        }
    }

    public static String normalizeSurfaceTexture(String id) {
        return SurfaceTexture.normalize(id);
    }

    /** Pushes the stored theme into the theme config and rebuilds the Theme variants. */
    public static void applyTheme() {
        ThemePreset preset = ThemePreset.byId(theme);
        ModContext.config().theme = preset.id();
        ModContext.config().style = preset.skin() == Skin.VANILLA ? "VANILLA" : "MODERN";
        ModContext.config().gridStyle = gridStyle;
        ModContext.config().surfaceTexture = surfaceTexture;
        Theme.reload();
    }

    public static boolean sidebarCollapsed() {
        return sidebarCollapsed;
    }

   public static void storeSidebarCollapsed(boolean value) {
        if (sidebarCollapsed != value) {
            sidebarCollapsed = value;
            markDirty();
        }
    }

    /** Explicit sidebar width in pixels, or {@link #SIDEBAR_WIDTH_AUTO} for the size-derived width. */
    public static int sidebarWidth() {
        return sidebarWidth;
    }

    public static void storeSidebarWidth(int value) {
        previewSidebarWidth(value);
    }

    /**
     * Applies a slider preview without touching disk. Call {@link #flushDisplay()}
     * when the drag finishes so a drag writes the config at most once.
     */
    public static boolean previewSidebarWidth(int value) {
        int normalized = normalizeSidebarWidth(value);
        if (normalized == sidebarWidth) {
            return false;
        }
        sidebarWidth = normalized;
        markDirty();
        return true;
    }

    public static int normalizeSidebarWidth(int value) {
        return CreativeLayout.normalizeSidebarWidth(value);
    }

    public static int cellSize() {
        return cellSize;
    }

    public static void storeCellSize(int value) {
        previewCellSize(value);
    }

    /** Cell-size counterpart of {@link #previewSidebarWidth(int)}. */
    public static boolean previewCellSize(int value) {
        int normalized = normalizeCell(value);
        if (normalized == cellSize) {
            return false;
        }
        cellSize = normalized;
        markDirty();
        return true;
    }

    /** Persists previewed display values (for example when a slider drag ends). */
    public static void flushDisplay() {
        flush();
    }

    public static int normalizeCell(int value) {
        return CreativeConfigCodec.normalizeCell(value);
    }

    public static String panelSize() {
        return panelSize;
    }

    public static String normalizePanelSize(String id) {
        return CreativeConfigCodec.normalizePanelSize(id);
    }

    public static List<CreativeLayout.PanelPreset> panelPresets() {
        return CreativeLayout.PANEL_PRESETS;
    }

    /** Index of the quick preset matching the current explicit size, or -1 for a custom size. */
    public static int panelPresetIndex() {
        return CreativeLayout.presetIndex(panelCols, panelRows);
    }

    /**
     * Applies a quick grid preset. Presets write explicit columns and rows and clear the legacy
     * panel-size cap so the preset values are used verbatim.
     */
    public static boolean storePanelPreset(int index) {
        List<CreativeLayout.PanelPreset> presets = CreativeLayout.PANEL_PRESETS;
        if (index < 0 || index >= presets.size()) {
            return false;
        }
        CreativeLayout.PanelPreset preset = presets.get(index);
        int nextCols = normalizePanelCols(preset.cols());
        int nextRows = normalizePanelRows(preset.rows());
        boolean changed = false;
        if (!PANEL_AUTO.equals(panelSize)) {
            panelSize = PANEL_AUTO;
            changed = true;
        }
        if (nextCols != panelCols) {
            panelCols = nextCols;
            changed = true;
        }
        if (nextRows != panelRows) {
            panelRows = nextRows;
            changed = true;
        }
        if (changed) {
            markDirty();
        }
        return changed;
    }

    /** Explicit column count for the creative grid, or 0 for the automatic size. */
    public static int panelCols() {
        return panelCols;
    }

    /** Explicit row count for the creative grid, or 0 for the automatic size. */
    public static int panelRows() {
        return panelRows;
    }

    public static void storePanelCols(int value) {
        previewPanelCols(value);
    }

    public static boolean previewPanelCols(int value) {
        int normalized = normalizePanelCols(value);
        if (normalized == panelCols) {
            return false;
        }
        panelCols = normalized;
        markDirty();
        return true;
    }

    public static void storePanelRows(int value) {
        previewPanelRows(value);
    }

    public static boolean previewPanelRows(int value) {
        int normalized = normalizePanelRows(value);
        if (normalized == panelRows) {
            return false;
        }
        panelRows = normalized;
        markDirty();
        return true;
    }

    public static int normalizePanelCols(int value) {
        return CreativeLayout.normalizePanelCols(value);
    }

    public static int normalizePanelRows(int value) {
        return CreativeLayout.normalizePanelRows(value);
    }

    public static String screenMode() {
        return screenMode;
    }

    public static void storeScreenMode(String id) {
        String normalized = normalizeScreenMode(id);
        if (!normalized.equals(screenMode)) {
            screenMode = normalized;
            markDirty();
        }
    }

    public static String normalizeScreenMode(String id) {
        return CreativeScreenPolicy.normalize(id);
    }

    public static boolean useCreativeInvScreen() {
        return CreativeScreenPolicy.creativeInvEnabled(screenMode);
    }

    /** Restores the display preferences (theme, slot style, surface texture, sidebar, panel, slot size and screen) to defaults. */
    public static void resetDisplay() {
        theme = THEME_VANILLA;
        gridStyle = GRID_BEVEL;
        surfaceTexture = SURFACE_AUTO;
        sidebarCollapsed = false;
        sidebarWidth = SIDEBAR_WIDTH_AUTO;
        cellSize = CELL_DEFAULT;
        panelSize = PANEL_AUTO;
        panelCols = CreativeLayout.PANEL_COLS_AUTO;
        panelRows = CreativeLayout.PANEL_ROWS_AUTO;
        screenMode = SCREEN_CREATIVEINV;
        markDirty();
        applyTheme();
    }

    /** Writes pending config changes immediately; called on screen close, logout and reload. */
    public static void flush() {
        if (editGeneration > persistedGeneration) {
            save();
        }
        ConfigWriter.awaitIdle();
    }

    /** Debounces config writes: rapid edits within one second collapse into one file write. */
    public static void tick() {
        if (editGeneration <= persistedGeneration) {
            dirtyTicks = 0;
            return;
        }
        if (++dirtyTicks >= SAVE_DELAY_TICKS) {
            dirtyTicks = 0;
            save();
        }
    }

    private static void markDirty() {
        editGeneration++;
        dirtyTicks = 0;
    }

    private static void save() {
        long generation = editGeneration;
        JsonObject obj = CreativeConfigCodec.toJson(tabOrder, modOrder, theme, gridStyle, surfaceTexture,
                sidebarCollapsed, sidebarWidth, cellSize, panelSize, panelCols, panelRows, screenMode);
        String json = GSON.toJson(obj);
        ConfigWriter.submit(FILE, json, (ok, error) -> {
            if (ok) {
                if (generation > persistedGeneration) {
                    persistedGeneration = generation;
                }
            } else {
                ModContext.LOGGER.warn("Could not write {}", FILE, error);
            }
        });
    }

}
