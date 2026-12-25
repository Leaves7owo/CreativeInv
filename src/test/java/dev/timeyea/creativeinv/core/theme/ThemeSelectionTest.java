package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ThemeSelectionTest {
    @Test
    void switchingToAGroupWithoutTheAppliedThemeLeavesNoCursor() {
        List<ThemePreset> dark = ThemeGroups.dark();
        assertEquals(-1, ThemeSelection.initialCursor(dark, ThemePreset.VANILLA));
        assertEquals(0, ThemeSelection.initialCursor(ThemeGroups.light(), ThemePreset.VANILLA));
        assertEquals(0, ThemeSelection.initialCursor(dark, ThemePreset.GRAPHITE));
    }

    @Test
    void firstMoveFromNoCursorStartsAtTheCorrespondingEnd() {
        assertEquals(0, ThemeSelection.move(-1, 1, 6));
        assertEquals(5, ThemeSelection.move(-1, -1, 6));
        assertEquals(2, ThemeSelection.move(1, 1, 6));
        assertEquals(0, ThemeSelection.move(5, 1, 6));
        assertEquals(5, ThemeSelection.move(0, -1, 6));
        assertEquals(-1, ThemeSelection.move(-1, 1, 0));
    }
}
