package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreativeConfigCodecTest {
    private static CreativeConfigCodec.Parsed parse(String text) {
        return CreativeConfigCodec.parse(JsonParser.parseString(text).getAsJsonObject());
    }

    @Test
    void emptyObjectYieldsDefaultsAndAsksForSchemaRewrite() {
        CreativeConfigCodec.Parsed parsed = parse("{}");
        assertEquals(List.of(), parsed.tabOrder());
        assertEquals(List.of(), parsed.modOrder());
        assertEquals("vanilla", parsed.theme());
        assertEquals("bevel", parsed.gridStyle());
        assertEquals("auto", parsed.surfaceTexture());
        assertFalse(parsed.sidebarCollapsed());
        assertEquals(0, parsed.sidebarWidth());
        assertEquals(18, parsed.cellSize());
        assertEquals("auto", parsed.panelSize());
        assertEquals(0, parsed.panelCols());
        assertEquals(0, parsed.panelRows());
        assertEquals("creativeinv", parsed.screenMode());
        assertFalse(parsed.futureSchema());
        assertTrue(parsed.needsRewrite());
    }

    @Test
    void validSchemaOneFileParsesEveryFieldWithoutRewrite() {
        CreativeConfigCodec.Parsed parsed = parse("""
                {
                  "schema": 1,
                  "theme": "ink",
                  "gridStyle": "card",
                  "surfaceTexture": "paper",
                  "creativeTabOrder": ["minecraft:building_blocks", "minecraft:tools"],
                  "modOrder": ["create", "custom:mine"],
                  "sidebarCollapsed": true,
                  "sidebarWidth": 140,
                  "cellSize": 22,
                  "panelSize": "medium",
                  "panelCols": 20,
                  "panelRows": 6,
                  "screenMode": "vanilla"
                }
                """);
        assertEquals(List.of("minecraft:building_blocks", "minecraft:tools"), parsed.tabOrder());
        assertEquals(List.of("create", "custom:mine"), parsed.modOrder());
        assertEquals("ink", parsed.theme());
        assertEquals("card", parsed.gridStyle());
        assertEquals("paper", parsed.surfaceTexture());
        assertTrue(parsed.sidebarCollapsed());
        assertEquals(140, parsed.sidebarWidth());
        assertEquals(22, parsed.cellSize());
        assertEquals("medium", parsed.panelSize());
        assertEquals(20, parsed.panelCols());
        assertEquals(6, parsed.panelRows());
        assertEquals("vanilla", parsed.screenMode());
        assertFalse(parsed.futureSchema());
        assertFalse(parsed.needsRewrite());
    }

    @Test
    void wrongFieldTypesFallBackPerFieldAndArraysKeepOnlyStrings() {
        CreativeConfigCodec.Parsed parsed = parse("""
                {
                  "schema": "1",
                  "theme": 5,
                  "gridStyle": true,
                  "surfaceTexture": {"id": "paper"},
                  "creativeTabOrder": ["a", 1, null, "b", false],
                  "modOrder": "create",
                  "sidebarCollapsed": "yes",
                  "sidebarWidth": "140",
                  "cellSize": "22",
                  "panelSize": 3,
                  "panelCols": "20",
                  "panelRows": true,
                  "screenMode": false
                }
                """);
        assertEquals(List.of("a", "b"), parsed.tabOrder());
        assertEquals(List.of(), parsed.modOrder());
        assertEquals("vanilla", parsed.theme());
        assertEquals("bevel", parsed.gridStyle());
        assertEquals("auto", parsed.surfaceTexture());
        assertFalse(parsed.sidebarCollapsed());
        assertEquals(0, parsed.sidebarWidth());
        assertEquals(18, parsed.cellSize());
        assertEquals("auto", parsed.panelSize());
        assertEquals(0, parsed.panelCols());
        assertEquals(0, parsed.panelRows());
        assertEquals("creativeinv", parsed.screenMode());
        // A non-numeric schema counts as missing, so the file is rewritten with schema 1.
        assertFalse(parsed.futureSchema());
        assertTrue(parsed.needsRewrite());
    }

    @Test
    void outOfRangeAndUnknownValuesAreNormalised() {
        CreativeConfigCodec.Parsed parsed = parse("""
                {
                  "schema": 1,
                  "theme": "unknown-theme",
                  "gridStyle": "unknown-grid",
                  "surfaceTexture": "unknown-surface",
                  "panelSize": "giant",
                  "screenMode": "unknown-screen",
                  "sidebarWidth": 50,
                  "cellSize": 999
                }
                """);
        assertEquals("vanilla", parsed.theme());
        assertEquals("bevel", parsed.gridStyle());
        assertEquals("auto", parsed.surfaceTexture());
        assertEquals("auto", parsed.panelSize());
        assertEquals("creativeinv", parsed.screenMode());
        assertEquals(96, parsed.sidebarWidth());
        assertEquals(28, parsed.cellSize());
        assertFalse(parsed.needsRewrite());

        CreativeConfigCodec.Parsed low = parse("""
                {"schema": 1, "sidebarWidth": 0, "cellSize": 1}
                """);
        assertEquals(0, low.sidebarWidth());
        assertEquals(12, low.cellSize());

        CreativeConfigCodec.Parsed high = parse("""
                {"schema": 1, "sidebarWidth": 9999}
                """);
        assertEquals(200, high.sidebarWidth());

        CreativeConfigCodec.Parsed sizes = parse("""
                {"schema": 1, "panelCols": 999, "panelRows": -3}
                """);
        assertEquals(CreativeLayout.MAX_COLS, sizes.panelCols());
        assertEquals(0, sizes.panelRows());

        CreativeConfigCodec.Parsed small = parse("""
                {"schema": 1, "panelCols": 1, "panelRows": 1}
                """);
        assertEquals(CreativeLayout.MIN_COLS, small.panelCols());
        assertEquals(CreativeLayout.MIN_ROWS, small.panelRows());
    }

    @Test
    void legacyNamesMigrateToClassicDarkAndRequestRewrite() {
        CreativeConfigCodec.Parsed slate = parse("""
                {"schema": 1, "theme": "slate", "screenMode": "slate"}
                """);
        assertEquals("classic_dark", slate.theme());
        assertEquals("creativeinv", slate.screenMode());
        assertTrue(slate.needsRewrite());

        CreativeConfigCodec.Parsed graphite = parse("""
                {"schema": 1, "theme": "graphite"}
                """);
        assertEquals("classic_dark", graphite.theme());
        assertTrue(graphite.needsRewrite());
    }

    @Test
    void legacyThemeGridStyleResolvesAgainstTheTheme() {
        CreativeConfigCodec.Parsed vanillaGrid = parse("""
                {"schema": 1, "theme": "vanilla", "gridStyle": "theme"}
                """);
        assertEquals("bevel", vanillaGrid.gridStyle());
        assertTrue(vanillaGrid.needsRewrite());

        CreativeConfigCodec.Parsed inkGrid = parse("""
                {"schema": 1, "theme": "ink", "gridStyle": "theme"}
                """);
        assertEquals("solid", inkGrid.gridStyle());
        assertTrue(inkGrid.needsRewrite());
    }

    @Test
    void otherModOrderIsMergedIntoModOrderAndRequestsRewrite() {
        CreativeConfigCodec.Parsed parsed = parse("""
                {
                  "schema": 1,
                  "modOrder": ["a", "b"],
                  "otherModOrder": ["b", "c", ""]
                }
                """);
        assertEquals(List.of("a", "b", "c"), parsed.modOrder());
        assertTrue(parsed.needsRewrite());
    }

    @Test
    void futureSchemaIsParsedButNotRewritten() {
        CreativeConfigCodec.Parsed parsed = parse("""
                {"schema": 2, "theme": "jade"}
                """);
        assertEquals("jade", parsed.theme());
        assertTrue(parsed.futureSchema());
        assertFalse(parsed.needsRewrite());
    }

    @Test
    void serialisedConfigRoundTripsThroughTheParser() {
        JsonObject json = CreativeConfigCodec.toJson(
                List.of("minecraft:tools"),
                List.of("create"),
                "ink",
                "checker",
                "stone",
                true,
                160,
                20,
                "small",
                18,
                7,
                "vanilla");
        CreativeConfigCodec.Parsed parsed = CreativeConfigCodec.parse(json);
        assertEquals(List.of("minecraft:tools"), parsed.tabOrder());
        assertEquals(List.of("create"), parsed.modOrder());
        assertEquals("ink", parsed.theme());
        assertEquals("checker", parsed.gridStyle());
        assertEquals("stone", parsed.surfaceTexture());
        assertTrue(parsed.sidebarCollapsed());
        assertEquals(160, parsed.sidebarWidth());
        assertEquals(20, parsed.cellSize());
        assertEquals("small", parsed.panelSize());
        assertEquals(18, parsed.panelCols());
        assertEquals(7, parsed.panelRows());
        assertEquals("vanilla", parsed.screenMode());
        assertFalse(parsed.futureSchema());
        assertFalse(parsed.needsRewrite());
    }

    @Test
    void legacyPanelPresetsMigrateToExplicitQuickPresets() {
        CreativeConfigCodec.Parsed medium = parse("""
                { "panelSize": "medium", "panelCols": 0, "panelRows": 0 }
                """);
        assertEquals("auto", medium.panelSize());
        assertEquals(16, medium.panelCols());
        assertEquals(9, medium.panelRows());
        assertTrue(medium.needsRewrite());

        CreativeConfigCodec.Parsed small = parse("""
                { "panelSize": "small" }
                """);
        assertEquals("auto", small.panelSize());
        assertEquals(12, small.panelCols());
        assertEquals(8, small.panelRows());
        assertTrue(small.needsRewrite());

        CreativeConfigCodec.Parsed explicit = parse("""
                { "schema": 1, "panelSize": "small", "panelCols": 14, "panelRows": 7 }
                """);
        assertEquals("small", explicit.panelSize());
        assertEquals(14, explicit.panelCols());
        assertEquals(7, explicit.panelRows());
        assertFalse(explicit.needsRewrite());
    }
}
