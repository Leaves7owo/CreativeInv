package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GridStyleTest {

    @Test
    void idsAreStableAndEveryValueRoundTrips() {
        assertEquals(List.of("solid", "checker", "card", "bevel"), GridStyle.ids());
        for (GridStyle style : GridStyle.values()) {
            assertEquals(style.id(), GridStyle.normalize(style.id()));
            assertSame(style, GridStyle.byId(style.id()));
        }
    }

    @Test
    void normalizeIsCaseInsensitiveAndFallsBackToSolid() {
        assertEquals("checker", GridStyle.normalize("  CHECKER "));
        assertEquals("bevel", GridStyle.normalize("Bevel"));
        assertEquals("solid", GridStyle.normalize("theme"));
        assertEquals("solid", GridStyle.normalize("huge"));
        assertEquals("solid", GridStyle.normalize(""));
        assertEquals("solid", GridStyle.normalize(null));
        assertSame(GridStyle.SOLID, GridStyle.byId("theme"));
        assertSame(GridStyle.SOLID, GridStyle.byId(null));
        assertSame(GridStyle.SOLID, GridStyle.byId("unknown"));
    }

    @Test
    void legacyFollowThemeMigratesToAnExplicitStyle() {
        assertEquals(GridStyle.BEVEL, GridStyle.fromLegacy("theme", "vanilla"));
        assertEquals(GridStyle.BEVEL, GridStyle.fromLegacy("  THEME ", "Vanilla"));
        assertEquals(GridStyle.SOLID, GridStyle.fromLegacy("theme", "graphite"));
        assertEquals(GridStyle.SOLID, GridStyle.fromLegacy("theme", "rose"));
        assertEquals(GridStyle.SOLID, GridStyle.fromLegacy("theme", null));
        assertEquals(GridStyle.CHECKER, GridStyle.fromLegacy("checker", "vanilla"));
        assertEquals(GridStyle.BEVEL, GridStyle.fromLegacy("bevel", "graphite"));
        assertEquals(GridStyle.SOLID, GridStyle.fromLegacy("unknown", "vanilla"));
    }

    @Test
    void checkerOverrideDerivesASubtleSecondColour() {
        for (String id : List.of("graphite", "midnight", "obsidian", "jade", "neon", "wine")) {
            ThemePreset preset = ThemePreset.byId(id);
            Palette p = preset.palette(0xFF8A1C1C);
            SlotStyle base = preset.slotStyle(p, Palette.dark(p.accent()));
            SlotStyle dark = base.withGrid(GridStyle.CHECKER, preset.checkerStyle(p, Palette.dark(p.accent())));
            assertTrue(dark.checker(), id + ": dark theme should derive a checker alternate");
            assertNotEquals(dark.fill(), dark.fill(true));
            assertEquals(p.surface(), base.fill(), id + ": dark slot layer should follow the theme surface");
            assertEquals(dark.fill(), base.fill(), id + ": checker base should stay on the theme surface");
            assertTrue(Colors.luminance(dark.fill(true)) > Colors.luminance(dark.fill()),
                  id + ": dark alternate should stay the lighter square");
            double contrast = Colors.contrast(dark.fill(), dark.fill(true));
            assertTrue(contrast >= 1.25 && contrast <= 1.8,
                  id + ": dark checker contrast " + contrast + " should be clear but not harsh");
            assertTrue(Colors.contrast(dark.fill(), p.bg()) >= 1.1,
                  id + ": lifted dark well should stand out from the panel background");
        }
        SlotStyle orphan = new SlotStyle(0xFF0F0F10, 0xFF0F0F10, 0xFF555555, 0, 0, 0x80FFFFFF)
              .withGrid(GridStyle.CHECKER);
        assertTrue(orphan.checker(), "an ad-hoc dark slot without a checker layer still gets a fallback alternate");
        assertTrue(Colors.luminance(orphan.fill(true)) > Colors.luminance(orphan.fill()));

        for (String id : List.of("porcelain", "ink", "rose", "parchment")) {
            ThemePreset preset = ThemePreset.byId(id);
            Palette p = preset.palette(0xFF8A1C1C);
            SlotStyle base = preset.slotStyle(p, p);
            SlotStyle light = base.withGrid(GridStyle.CHECKER, preset.checkerStyle(p, p));
            assertTrue(light.checker(), id + ": light theme should derive a checker alternate");
            assertNotEquals(light.fill(), light.fill(true));
            assertTrue(Colors.luminance(light.fill(true)) > Colors.luminance(light.fill()),
                  id + ": light alternate should brighten toward the background instead of muddying");
            assertTrue(Colors.contrast(light.fill(), light.fill(true)) < 1.6,
                  id + ": light checker contrast should stay subtle");
            assertTrue(Colors.contrast(light.fill(true), p.bg()) < Colors.contrast(light.fill(), p.bg()),
                  id + ": alternate should sit closer to the background");
        }
    }

    @Test
    void bevelEdgesStayVisibleOnDarkAndLightWells() {
        for (String id : List.of("graphite", "midnight", "obsidian", "jade", "neon", "wine")) {
            ThemePreset preset = ThemePreset.byId(id);
            Palette p = preset.palette(0xFF8A1C1C);
            SlotStyle s = preset.slotStyle(p, Palette.dark(p.accent())).withGrid(GridStyle.BEVEL);
            assertTrue(Colors.luminance(s.bevelDark()) > Colors.luminance(s.fill()),
                  id + ": dark-well bevel edge must be lighter than the fill");
            assertTrue(Colors.luminance(s.bevelLight()) > Colors.luminance(s.bevelDark()),
                  id + ": highlight edge should be brighter than the top/left edge");
            assertTrue(Colors.contrast(s.bevelDark(), s.fill()) >= 1.3,
                  id + ": dark-well top/left edge too faint");
        }
        for (String id : List.of("porcelain", "ink", "rose", "parchment")) {
            Palette p = ThemePreset.byId(id).palette(0xFF8A1C1C);
            SlotStyle s = ThemePreset.byId(id).slotStyle(p, p).withGrid(GridStyle.BEVEL);
            assertTrue(Colors.luminance(s.bevelDark()) < Colors.luminance(s.fill()),
                  id + ": light-well top/left edge should darken");
            assertTrue(Colors.luminance(s.bevelLight()) > Colors.luminance(s.fill()),
                  id + ": light-well bottom/right edge should lighten");
        }
    }

    @Test
    void nonCheckerOverridesCollapseTheAlternateFill() {
        SlotStyle rainbow = new SlotStyle(0xFF8B8B8B, 0xFFA3A3A3, 0xFF737373, 0, 0, 0x80FFFFFF);
        assertTrue(rainbow.checker());
        assertEquals(0xFFA3A3A3, rainbow.withGrid(GridStyle.CHECKER).fill(true));
        assertEquals(0xFF8B8B8B, rainbow.withGrid(GridStyle.CHECKER).fill(false));

        for (GridStyle style : List.of(GridStyle.SOLID, GridStyle.CARD, GridStyle.BEVEL)) {
            SlotStyle forced = rainbow.withGrid(style);
            assertFalse(forced.checker(), style + ": only checkerboard keeps two fills");
            assertEquals(forced.fill(), forced.fill(true), style + ": alternate collapses to the main fill");
        }
    }
}
