package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ThemeGroupsTest {
    @Test
    void lightAndDarkGroupsCoverEveryThemeInBuiltInOrder() {
        assertEquals(List.of(ThemePreset.VANILLA, ThemePreset.PORCELAIN, ThemePreset.INK,
                ThemePreset.ROSE, ThemePreset.PARCHMENT), ThemeGroups.light());
        assertEquals(List.of(ThemePreset.CLASSIC_DARK, ThemePreset.MIDNIGHT, ThemePreset.OBSIDIAN,
                ThemePreset.JADE, ThemePreset.NEON, ThemePreset.WINE), ThemeGroups.dark());
        assertEquals(ThemePreset.values().length, ThemeGroups.light().size() + ThemeGroups.dark().size());
    }

    @Test
    void orderedCyclePutsClassicGrayFirstThenLightThenDark() {
        List<ThemePreset> expected = List.of(ThemePreset.VANILLA, ThemePreset.PORCELAIN, ThemePreset.INK,
                ThemePreset.ROSE, ThemePreset.PARCHMENT, ThemePreset.CLASSIC_DARK, ThemePreset.MIDNIGHT,
                ThemePreset.OBSIDIAN, ThemePreset.JADE, ThemePreset.NEON, ThemePreset.WINE);
        assertEquals(expected, ThemeGroups.ordered());
        assertEquals(List.of("vanilla", "porcelain", "ink", "rose", "parchment", "classic_dark",
                "midnight", "obsidian", "jade", "neon", "wine"), ThemeGroups.ids());
    }

    @Test
    void isLightMatchesGroupMembership() {
        for (ThemePreset preset : ThemePreset.values()) {
            boolean light = ThemeGroups.light().contains(preset);
            assertEquals(light, ThemeGroups.isLight(preset), preset.id());
            assertFalse(ThemeGroups.light().contains(preset) && ThemeGroups.dark().contains(preset), preset.id());
        }
        assertTrue(ThemeGroups.isLight(ThemePreset.VANILLA));
        assertFalse(ThemeGroups.isLight(ThemePreset.CLASSIC_DARK));
    }
}
