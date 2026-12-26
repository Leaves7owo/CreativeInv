package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProceduralTexturesTest {
    private static final int ACCENT = Palette.DEFAULT_ACCENT;

    @Test
    void autoTextureRecommendationsMatchThemes() {
        assertEquals(SurfaceTexture.PAPER, ThemeTextureDefaults.recommend(ThemePreset.PARCHMENT));
        assertEquals(SurfaceTexture.FINE_PAPER, ThemeTextureDefaults.recommend(ThemePreset.INK));
        assertEquals(SurfaceTexture.STONE, ThemeTextureDefaults.recommend(ThemePreset.VANILLA));
        assertEquals(SurfaceTexture.STONE, ThemeTextureDefaults.recommend(ThemePreset.CLASSIC_DARK));
        for (ThemePreset preset : ThemePreset.values()) {
            if (preset != ThemePreset.PARCHMENT && preset != ThemePreset.INK
                    && preset != ThemePreset.VANILLA && preset != ThemePreset.CLASSIC_DARK) {
                assertEquals(SurfaceTexture.NONE, ThemeTextureDefaults.recommend(preset), preset.id());
            }
        }
        assertEquals("paper", SurfaceTexture.PAPER.id());
        assertTrue(SurfaceTexture.PAPER.textured());
        assertFalse(SurfaceTexture.NONE.textured());
        assertFalse(SurfaceTexture.AUTO.textured());
    }

    @Test
    void surfaceTextureConfigUsesAutoDefaultAndExplicitChoiceOverridesTheme() {
        assertEquals(List.of("auto", "none", "paper", "fine_paper", "stone", "canvas", "leather", "plaster", "micro"),
                SurfaceTexture.ids());
        assertEquals(SurfaceTexture.AUTO, SurfaceTexture.byId(null));
        assertEquals(SurfaceTexture.AUTO, SurfaceTexture.byId("bogus"));
        assertEquals(SurfaceTexture.FINE_PAPER, SurfaceTexture.byId(" Fine_Paper "));
        assertEquals(SurfaceTexture.NONE, ThemeTextureDefaults.resolve(SurfaceTexture.AUTO, ThemePreset.MIDNIGHT));
        assertEquals(SurfaceTexture.PAPER, ThemeTextureDefaults.resolve(SurfaceTexture.AUTO, ThemePreset.PARCHMENT));
        assertEquals(SurfaceTexture.STONE, ThemeTextureDefaults.resolve(SurfaceTexture.AUTO, ThemePreset.CLASSIC_DARK));
        // Explicit patterns apply to every theme, including dark ones.
        assertEquals(SurfaceTexture.STONE, ThemeTextureDefaults.resolve(SurfaceTexture.STONE, ThemePreset.MIDNIGHT));
        assertEquals(SurfaceTexture.PAPER, ThemeTextureDefaults.resolve(SurfaceTexture.PAPER, ThemePreset.OBSIDIAN));
    }

    @Test
    void extendedTexturesAreOpaqueSubtleAndDistinct() {
        List<SurfaceTexture> extended = List.of(SurfaceTexture.CANVAS, SurfaceTexture.LEATHER,
                SurfaceTexture.PLASTER, SurfaceTexture.MICRO);
        Palette light = ThemePreset.INK.palette(ACCENT);
        Palette dark = ThemePreset.MIDNIGHT.palette(ACCENT);
        for (SurfaceTexture surface : extended) {
            assertTrue(surface.textured(), surface.id());
            assertEquals(surface, SurfaceTexture.byId(surface.id()));
            for (Palette p : List.of(light, dark)) {
                int[] pixels = ProceduralTextures.panel(surface, p);
                assertEquals(ProceduralTextures.PANEL_SIZE * ProceduralTextures.PANEL_SIZE, pixels.length);
                long r = 0;
                long g = 0;
                long b = 0;
                for (int pixel : pixels) {
                    assertEquals(255, Colors.alpha(pixel), surface.id());
                    assertTrue(channelDistance(pixel, p.bg()) <= 24, surface.id() + " grain too strong");
                    r += Colors.red(pixel);
                    g += Colors.green(pixel);
                    b += Colors.blue(pixel);
                }
                int average = Colors.argb(255, (int)(r / pixels.length), (int)(g / pixels.length), (int)(b / pixels.length));
                assertTrue(Colors.contrast(average, p.bg()) < 1.25, surface.id());
                assertTrue(Colors.contrast(p.text(), average) >= 4.5, surface.id());
            }
        }
        for (int i = 0; i < extended.size(); i++) {
            for (int j = i + 1; j < extended.size(); j++) {
                assertFalse(Arrays.equals(ProceduralTextures.panel(extended.get(i), light),
                        ProceduralTextures.panel(extended.get(j), light)),
                        extended.get(i).id() + " vs " + extended.get(j).id());
            }
        }
    }

    @Test
    void darkThemesAcceptExplicitPatternsWithReducedGrain() {
        Palette p = ThemePreset.MIDNIGHT.palette(ACCENT);
        int[] pixels = ProceduralTextures.panel(SurfaceTexture.PAPER, p);
        for (int pixel : pixels) {
            assertEquals(255, Colors.alpha(pixel));
            assertTrue(channelDistance(pixel, p.bg()) <= 24, "dark grain too strong");
        }
        long r = 0;
        long g = 0;
        long b = 0;
        for (int pixel : pixels) {
            r += Colors.red(pixel);
            g += Colors.green(pixel);
            b += Colors.blue(pixel);
        }
        int avg = Colors.argb(255, (int)(r / pixels.length), (int)(g / pixels.length), (int)(b / pixels.length));
        assertTrue(Colors.contrast(avg, p.bg()) < 1.25);
        assertTrue(Colors.contrast(p.text(), avg) >= 4.5);
    }

    @Test
    void generatorsAreDeterministic() {
        Palette p = ThemePreset.PARCHMENT.palette(ACCENT);
        assertArrayEquals(ProceduralTextures.panel(SurfaceTexture.PAPER, p),
                ProceduralTextures.panel(SurfaceTexture.PAPER, p));
        for (SurfaceTexture surface : SurfaceTexture.values()) {
            assertEquals(ProceduralTextures.PANEL_SIZE * ProceduralTextures.PANEL_SIZE,
                    ProceduralTextures.panel(surface, p).length);
        }
    }

    @Test
    void panelTilesAreOpaqueAndStayCloseToTheBackground() {
        for (ThemePreset preset : ThemePreset.values()) {
            SurfaceTexture surface = ThemeTextureDefaults.recommend(preset);
            if (!surface.textured()) {
                continue;
            }
            Palette p = preset.palette(ACCENT);
            int[] pixels = ProceduralTextures.panel(surface, p);
            for (int pixel : pixels) {
                assertEquals(255, Colors.alpha(pixel), preset.id());
                assertTrue(channelDistance(pixel, p.bg()) <= 24, preset.id() + " grain too strong");
            }
        }
    }

    @Test
    void everyTexturedThemeGetsASubtleGrain() {
        for (ThemePreset preset : ThemePreset.values()) {
            SurfaceTexture surface = ThemeTextureDefaults.recommend(preset);
            if (!surface.textured()) {
                continue;
            }
            Palette p = preset.palette(ACCENT);
            int[] pixels = ProceduralTextures.panel(surface, p);
            long r = 0;
            long g = 0;
            long b = 0;
            for (int pixel : pixels) {
                r += Colors.red(pixel);
                g += Colors.green(pixel);
                b += Colors.blue(pixel);
            }
            int average = Colors.argb(255,
                    (int)(r / pixels.length),
                    (int)(g / pixels.length),
                    (int)(b / pixels.length));
            assertTrue(Colors.contrast(average, p.bg()) < 1.25, preset.id());
            assertTrue(Colors.contrast(p.text(), average) >= 4.5, preset.id());
        }
    }

    private static int channelDistance(int a, int b) {
        return Math.max(Math.abs(Colors.red(a) - Colors.red(b)),
                Math.max(Math.abs(Colors.green(a) - Colors.green(b)), Math.abs(Colors.blue(a) - Colors.blue(b))));
    }

}
