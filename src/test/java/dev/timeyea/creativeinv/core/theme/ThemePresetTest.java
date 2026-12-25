package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ThemePresetTest {

    private static final List<String> EXPECTED_IDS = List.of(
         "graphite", "porcelain", "ink", "rose", "midnight",
         "obsidian", "jade", "neon", "wine", "parchment", "vanilla");

   @Test
   void idsAreUniqueAndContainEveryBuiltInTheme() {
      List<String> ids = ThemePreset.ids();
      assertEquals(EXPECTED_IDS, ids);
      assertEquals(ids.size(), new HashSet<>(ids).size());
      for (ThemePreset preset : ThemePreset.values()) {
         assertEquals(preset.id(), ThemePreset.normalize(preset.id()));
         assertSame(preset, ThemePreset.byId(preset.id()));
      }
   }

   @Test
    void normalizeIsCaseInsensitiveAndFallsBackToGraphite() {
      assertEquals("midnight", ThemePreset.normalize("  MIDNIGHT "));
      assertEquals("vanilla", ThemePreset.normalize("Vanilla"));
      assertEquals("graphite", ThemePreset.normalize("huge"));
      assertEquals("graphite", ThemePreset.normalize(""));
      assertEquals("graphite", ThemePreset.normalize(null));
      assertSame(ThemePreset.ROSE, ThemePreset.byId("Rose"));
      assertSame(ThemePreset.GRAPHITE, ThemePreset.byId("unknown"));
      assertSame(ThemePreset.GRAPHITE, ThemePreset.byId(null));
      assertSame(ThemePreset.GRAPHITE, ThemePreset.byId("slate"));
   }

   @Test
   void everyBuiltInThemeHasReadableTextAndAccents() {
      for (ThemePreset preset : ThemePreset.values()) {
         Palette p = preset.palette(0xFF8A1C1C);
         assertNotNull(p);
         assertTrue(Colors.contrast(p.text(), p.bg()) >= 4.5,
               preset.id() + ": text on bg too low");
         assertTrue(Colors.contrast(p.text(), p.surface()) >= 4.5,
               preset.id() + ": text on surface too low");
         assertTrue(Colors.contrast(p.text(), p.surfaceActive()) >= 4.5,
               preset.id() + ": text on surfaceActive too low");
         assertTrue(Colors.contrast(p.textMuted(), p.bg()) >= 4.5,
               preset.id() + ": muted text on bg too low");
         assertTrue(Colors.contrast(p.textMuted(), p.surface()) >= 4.0,
               preset.id() + ": muted text on surface too low");
         assertTrue(Colors.contrast(p.accentText(), p.accent()) >= 4.0,
               preset.id() + ": accent text on accent too low");
      }
   }

   @Test
    void onlyGraphiteFollowsTheConfiguredAccent() {
      int configured = 0xFF00FF00;
      assertEquals(configured, ThemePreset.GRAPHITE.palette(configured).accent());
      for (ThemePreset preset : ThemePreset.values()) {
         if (preset == ThemePreset.GRAPHITE) {
            continue;
         }

         Palette a = preset.palette(0xFF00FF00);
         Palette b = preset.palette(0xFF123456);
         assertEquals(a.accent(), b.accent(), preset.id() + " should keep its built-in accent");
         assertNotEquals(configured, a.accent(), preset.id() + " should not use the configured accent");
      }
   }

   @Test
    void modernThemesUseDarkChromeAndOnlyGraphiteIsTranslucent() {
      for (ThemePreset preset : ThemePreset.values()) {
         if (preset == ThemePreset.VANILLA) {
            assertEquals(Skin.VANILLA, preset.skin());
            assertTrue(!preset.translucent());
         } else {
            assertEquals(Skin.DARK, preset.skin());
         }
         assertEquals(preset == ThemePreset.GRAPHITE, preset.translucent(),
                preset.id() + ": only Graphite may keep translucent panels");
      }
   }

    @Test
    void themeIdsAreDistinctFromUnusedValues() {
       Set<String> ids = new HashSet<>(ThemePreset.ids());
       assertEquals(11, ids.size());
       assertEquals("graphite", ThemePreset.normalize("Slate "));
    }

    @Test
    void parchmentThemeUsesWarmPaperChromeWithDeeperWells() {
       ThemePreset preset = ThemePreset.PARCHMENT;
       Palette p = preset.palette(0xFF00FF00);
       assertEquals(Skin.DARK, preset.skin());
       assertFalse(preset.translucent());
       assertFalse(preset.textShadow());
       assertEquals("parchment", preset.id());
        assertEquals(Colors.fromHex("C7A78B", 0), p.bg());
        assertEquals(Colors.fromHex("D8BCA6", 0), p.border(), "paper highlight matches the Lithos frame");
        assertEquals(Colors.fromHex("575055", 0), p.borderStrong(), "dark outer line matches the Lithos frame");
       assertTrue(Colors.luminance(p.bg()) > 0.5F, "paper panel should use the light chrome layer");
       assertTrue(Colors.red(p.bg()) > Colors.blue(p.bg()), "paper panel should stay warm");
       assertTrue(Colors.contrast(p.danger(), p.bg()) >= 4.5, "danger text on paper");
       assertTrue(Colors.contrast(p.success(), p.bg()) >= 4.5, "success text on paper");
       assertTrue(Colors.contrast(p.warning(), p.bg()) >= 4.5, "warning text on paper");

       SlotStyle s = preset.slotStyle(p, p);
       assertFalse(s.checker());
       assertTrue(Colors.luminance(s.fill()) < Colors.luminance(p.bg()),
             "parchment wells sit deeper than the paper panel");
       assertTrue(Colors.contrast(-1, s.fill()) >= 4.5, "white item counts should read on the well");
       assertTrue(Colors.contrast(s.border(), s.fill()) >= 1.5, "well border should stay visible");
        assertEquals(Colors.withAlpha(p.accent(), 96), s.highlight());
        assertEquals(Colors.fromHex("6A4B33", 0), s.border(), "well frame follows the Lithos groove");
        assertEquals(Colors.fromHex("5E4130", 0), s.bevelDark(), "inset shadow stays warm brown");
        assertEquals(Colors.fromHex("D8BCA6", 0), s.bevelLight(), "inset highlight stays warm cream");
    }

    @Test
    void lightThemesUseLightSlotsAndDarkThemesUseDarkSlots() {
       for (String id : List.of("porcelain", "ink", "rose")) {
          ThemePreset preset = ThemePreset.byId(id);
          Palette p = preset.palette(0xFF8A1C1C);
          SlotStyle s = preset.slotStyle(p, p);
          assertTrue(Colors.luminance(s.fill()) > 0.6, id + ": light slot fill");
          assertTrue(Colors.contrast(p.text(), s.fill()) >= 4.5, id + ": text on slot too low");
          assertTrue(Colors.contrast(s.fill(), p.surface()) >= 1.1, id + ": slot should stand out from panel");
          assertTrue(Colors.contrast(s.border(), s.fill()) >= 1.1, id + ": slot border too faint");
       }
        for (String id : List.of("graphite", "midnight", "obsidian", "jade", "neon", "wine")) {
          ThemePreset preset = ThemePreset.byId(id);
          Palette p = preset.palette(0xFF8A1C1C);
          SlotStyle s = preset.slotStyle(p, Palette.dark(p.accent()));
          assertTrue(Colors.luminance(s.fill()) < 0.25, id + ": dark slot fill");
          assertTrue(Colors.contrast(p.text(), s.fill()) >= 4.5, id + ": text on slot too low");
          assertEquals(p.surface(), s.fill(), id + ": dark slot fill should follow the theme surface");
          assertEquals(Colors.withAlpha(p.borderStrong(), 208), s.border(),
                id + ": dark slot border should follow the theme border");
        }
       Palette vanilla = ThemePreset.VANILLA.palette(0xFF8A1C1C);
       SlotStyle vs = ThemePreset.VANILLA.slotStyle(vanilla, vanilla);
       assertEquals(Colors.brighten(vanilla.bg(), -0.32F), vs.fill());
    }

   @Test
   void everyPresetDrawsTextWithoutShadow() {
      for (ThemePreset preset : ThemePreset.values()) {
         assertFalse(preset.textShadow(), preset.id() + ": built-in themes draw shadowless text");
      }
   }

    @Test
    void noPresetStartsAsCheckerboardAndRemovedRainbowFallsBackToGraphite() {
       assertEquals("graphite", ThemePreset.normalize("rainbow"));
       assertSame(ThemePreset.GRAPHITE, ThemePreset.byId("rainbow"));
       for (ThemePreset preset : ThemePreset.values()) {
          Palette p = preset.palette(0xFF8A1C1C);
          SlotStyle s = preset.slotStyle(p, Palette.dark(p.accent()));
          assertFalse(s.checker(), preset.id() + ": no built-in preset defaults to a checkerboard");
          assertEquals(s.fill(), s.fill(true));
       }
    }

    @Test
    void checkerColoursComeFromTheThemeSlotLayerNotTheChromePalette() {
       for (ThemePreset preset : ThemePreset.values()) {
          Palette p = preset.palette(0xFF8A1C1C);
          Palette container = preset.skin() == Skin.VANILLA || Colors.luminance(p.bg()) > 0.5F
                ? p : Palette.dark(p.accent());
          SlotStyle base = preset.slotStyle(p, container);
          SlotStyle checker = preset.checkerStyle(p, container);
          assertTrue(checker.checker(), preset.id() + ": checker layer needs two fills");
          assertEquals(base.fill(), checker.fill(), preset.id() + ": checker base stays the theme well");
          assertNotEquals(checker.fill(), checker.fill(true), preset.id() + ": checker needs a second colour");
          assertTrue(Colors.luminance(checker.fill(true)) > Colors.luminance(checker.fill()),
                preset.id() + ": checker alternate should be the lighter square");
          assertTrue(Colors.contrast(checker.fill(), checker.fill(true)) < 1.8,
                preset.id() + ": checker contrast should stay clear but not harsh");
          SlotStyle viaGrid = base.withGrid(GridStyle.CHECKER, checker);
          assertSame(checker, viaGrid, preset.id() + ": withGrid must use the theme checker layer verbatim");
          SlotStyle collapsed = checker.withGrid(GridStyle.SOLID);
          assertFalse(collapsed.checker(), preset.id() + ": non-checker styles collapse the alternate");
          assertEquals(checker.fill(), collapsed.fill(true));
          assertEquals(checker.fill(), collapsed.fill());
       }
    }
}
