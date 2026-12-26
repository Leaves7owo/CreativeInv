package dev.timeyea.creativeinv.menu.client.creative;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.timeyea.creativeinv.client.CreativeScreenPolicy;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Skin;
import dev.timeyea.creativeinv.core.theme.SurfaceTexture;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.theme.ThemeGroups;
import dev.timeyea.creativeinv.core.theme.ThemePreset;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
    public static final List<String> PANEL_SIZES = List.of(PANEL_AUTO, PANEL_MEDIUM, PANEL_SMALL);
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
    private static List<String> otherModOrder = List.of();
    /** True while the loaded config still uses the pre-0.13 single combined mod order. */
    private static boolean legacyModOrder = false;
    private static String theme = THEME_VANILLA;
    private static String gridStyle = GRID_BEVEL;
    private static String surfaceTexture = SURFACE_AUTO;
    private static boolean sidebarCollapsed = false;
    private static int sidebarWidth = SIDEBAR_WIDTH_AUTO;
    private static int cellSize = CELL_DEFAULT;
    private static String panelSize = PANEL_AUTO;
    private static String screenMode = SCREEN_CREATIVEINV;

    private CreativeConfig() {
    }

    public static void load() {
        Path source = Files.exists(FILE) ? FILE : (Files.exists(LEGACY_FILE) ? LEGACY_FILE : null);
        if (source == null) {
            return;
        }
        try {
            legacyModOrder = false;
            JsonObject obj = JsonParser.parseString(Files.readString(source, StandardCharsets.UTF_8)).getAsJsonObject();
            if (obj.has("creativeTabOrder") && obj.get("creativeTabOrder").isJsonArray()) {
                List<String> order = new ArrayList<>();
                for (var element : obj.getAsJsonArray("creativeTabOrder")) {
                    order.add(element.getAsString());
                }
                tabOrder = List.copyOf(order);
            }
            if (obj.has("modOrder") && obj.get("modOrder").isJsonArray()) {
                List<String> order = new ArrayList<>();
                for (var element : obj.getAsJsonArray("modOrder")) {
                    if (element.isJsonPrimitive()) {
                        order.add(element.getAsString());
                    }
                }
                modOrder = ModOrder.normalize(order);
                legacyModOrder = !obj.has("otherModOrder");
            }
            if (obj.has("otherModOrder") && obj.get("otherModOrder").isJsonArray()) {
                List<String> order = new ArrayList<>();
                for (var element : obj.getAsJsonArray("otherModOrder")) {
                    if (element.isJsonPrimitive()) {
                        order.add(element.getAsString());
                    }
                }
                otherModOrder = ModOrder.normalize(order);
            }
            boolean legacyNames = false;
            if (obj.has("theme") && obj.get("theme").isJsonPrimitive()) {
                String rawTheme = obj.get("theme").getAsString();
                // "graphite" (and its older id "slate") migrate to Classic Dark.
                String legacyTheme = rawTheme.trim().toLowerCase(Locale.ROOT);
                legacyNames = "slate".equals(legacyTheme) || "graphite".equals(legacyTheme);
                theme = normalizeTheme(rawTheme);
            }
            boolean legacyGrid = false;
            if (obj.has("gridStyle") && obj.get("gridStyle").isJsonPrimitive()) {
                String raw = obj.get("gridStyle").getAsString();
                legacyGrid = "theme".equalsIgnoreCase(raw.trim());
                gridStyle = legacyGrid ? GridStyle.fromLegacy(raw, theme).id() : normalizeGridStyle(raw);
            }
            if (obj.has("surfaceTexture") && obj.get("surfaceTexture").isJsonPrimitive()) {
                surfaceTexture = normalizeSurfaceTexture(obj.get("surfaceTexture").getAsString());
            }
            if (obj.has("sidebarCollapsed") && obj.get("sidebarCollapsed").isJsonPrimitive()) {
                sidebarCollapsed = obj.get("sidebarCollapsed").getAsBoolean();
            }
            if (obj.has("sidebarWidth") && obj.get("sidebarWidth").isJsonPrimitive()) {
                sidebarWidth = normalizeSidebarWidth(obj.get("sidebarWidth").getAsInt());
            }
            if (obj.has("cellSize") && obj.get("cellSize").isJsonPrimitive()) {
                cellSize = normalizeCell(obj.get("cellSize").getAsInt());
            }
            if (obj.has("panelSize") && obj.get("panelSize").isJsonPrimitive()) {
                panelSize = normalizePanelSize(obj.get("panelSize").getAsString());
            }
            if (obj.has("screenMode") && obj.get("screenMode").isJsonPrimitive()) {
                String rawScreen = obj.get("screenMode").getAsString();
                legacyNames |= "slate".equalsIgnoreCase(rawScreen.trim());
                screenMode = normalizeScreenMode(rawScreen);
            }
            if (legacyGrid || legacyNames || !FILE.equals(source)) {
                save();
            }
        } catch (Exception e) {
            ModContext.LOGGER.warn("Could not read {}: {}", source, e.toString());
            tabOrder = List.of();
            modOrder = List.of();
            otherModOrder = List.of();
            legacyModOrder = false;
            theme = THEME_VANILLA;
            gridStyle = GRID_BEVEL;
            surfaceTexture = SURFACE_AUTO;
            sidebarCollapsed = false;
            sidebarWidth = SIDEBAR_WIDTH_AUTO;
            cellSize = CELL_DEFAULT;
            panelSize = PANEL_AUTO;
            screenMode = SCREEN_CREATIVEINV;
        }
    }

    public static List<String> stored() {
        return tabOrder;
    }

    public static void store(List<String> order) {
        tabOrder = List.copyOf(order);
        save();
    }

    public static void reset() {
        store(List.of());
    }

    /** Stored first-level mod group order; namespaces that are not listed follow in default order. */
    public static List<String> modOrder() {
        return modOrder;
    }

    /** Stored trailing "other mods" bucket order for single-tab mods. */
    public static List<String> otherModOrder() {
        return otherModOrder;
    }

    /** True when the on-disk config predates the two-zone layout and still needs splitting. */
    public static boolean modOrderLegacy() {
        return legacyModOrder;
    }

    public static void storeModOrder(List<String> order) {
        storeModLayout(order, otherModOrder);
    }

    /** Stores both first-level zones atomically and clears the legacy flag. */
    public static void storeModLayout(List<String> pinned, List<String> bucket) {
        List<String> nextPinned = ModOrder.normalize(pinned);
        List<String> nextBucket = new ArrayList<>(ModOrder.normalize(bucket));
        nextBucket.removeAll(nextPinned);
        if (!nextPinned.equals(modOrder) || !nextBucket.equals(otherModOrder) || legacyModOrder) {
            modOrder = nextPinned;
            otherModOrder = List.copyOf(nextBucket);
            legacyModOrder = false;
            save();
        }
    }

    public static void resetModOrder() {
        if (!modOrder.isEmpty() || !otherModOrder.isEmpty() || legacyModOrder) {
            modOrder = List.of();
            otherModOrder = List.of();
            legacyModOrder = false;
            save();
        }
    }

    public static String theme() {
        return theme;
    }

    public static void storeTheme(String id) {
        theme = normalizeTheme(id);
        save();
    }

    public static String normalizeTheme(String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if ("slate".equals(lower) || "graphite".equals(lower)) {
                return THEME_CLASSIC_DARK;
            }
            if (THEMES.contains(lower)) {
                return lower;
            }
        }
        return THEME_VANILLA;
    }

    public static String gridStyle() {
        return gridStyle;
    }

    public static void storeGridStyle(String id) {
        String normalized = normalizeGridStyle(id);
        if (!normalized.equals(gridStyle)) {
            gridStyle = normalized;
            save();
        }
    }

    public static String normalizeGridStyle(String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            if (GRID_STYLES.contains(lower)) {
                return lower;
            }
        }
        return GRID_BEVEL;
    }

    public static String surfaceTexture() {
        return surfaceTexture;
    }

    public static void storeSurfaceTexture(String id) {
        String normalized = normalizeSurfaceTexture(id);
        if (!normalized.equals(surfaceTexture)) {
            surfaceTexture = normalized;
            save();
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
        sidebarCollapsed = value;
        save();
    }

    /** Explicit sidebar width in pixels, or {@link #SIDEBAR_WIDTH_AUTO} for the size-derived width. */
    public static int sidebarWidth() {
        return sidebarWidth;
    }

    public static void storeSidebarWidth(int value) {
        int normalized = normalizeSidebarWidth(value);
        if (normalized != sidebarWidth) {
            sidebarWidth = normalized;
            save();
        }
    }

    public static int normalizeSidebarWidth(int value) {
        return CreativeLayout.normalizeSidebarWidth(value);
    }

    public static int cellSize() {
        return cellSize;
    }

    public static void storeCellSize(int value) {
        int normalized = normalizeCell(value);
        if (normalized != cellSize) {
            cellSize = normalized;
            save();
        }
    }

    public static int normalizeCell(int value) {
        return Math.max(CELL_MIN, Math.min(CELL_MAX, value));
    }

    public static String panelSize() {
        return panelSize;
    }

    public static void storePanelSize(String id) {
        String normalized = normalizePanelSize(id);
        if (!normalized.equals(panelSize)) {
            panelSize = normalized;
            save();
        }
    }

    public static String normalizePanelSize(String id) {
        if (id != null) {
            String lower = id.toLowerCase(Locale.ROOT);
            if (PANEL_SIZES.contains(lower)) {
                return lower;
            }
        }
        return PANEL_AUTO;
    }

    public static String screenMode() {
        return screenMode;
    }

    public static void storeScreenMode(String id) {
        String normalized = normalizeScreenMode(id);
        if (!normalized.equals(screenMode)) {
            screenMode = normalized;
            save();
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
        screenMode = SCREEN_CREATIVEINV;
        save();
        applyTheme();
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("theme", theme);
            obj.addProperty("gridStyle", gridStyle);
            obj.addProperty("surfaceTexture", surfaceTexture);
            JsonArray arr = new JsonArray();
            tabOrder.forEach(arr::add);
            obj.add("creativeTabOrder", arr);
            JsonArray mods = new JsonArray();
            modOrder.forEach(mods::add);
            obj.add("modOrder", mods);
            JsonArray otherMods = new JsonArray();
            otherModOrder.forEach(otherMods::add);
            obj.add("otherModOrder", otherMods);
            obj.addProperty("sidebarCollapsed", sidebarCollapsed);
            obj.addProperty("sidebarWidth", sidebarWidth);
            obj.addProperty("cellSize", cellSize);
            obj.addProperty("panelSize", panelSize);
            obj.addProperty("screenMode", screenMode);
            Files.writeString(FILE, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ModContext.LOGGER.warn("Could not write {}: {}", FILE, e.toString());
        }
    }
}
