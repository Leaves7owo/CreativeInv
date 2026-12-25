package dev.timeyea.creativeinv.core.theme;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Pure selection math for the theme picker. The picker keeps two distinct
 * concepts: the applied theme (rendered with the checked/accent state) and the
 * keyboard cursor (focus only). Switching to a group that does not contain the
 * applied theme yields no cursor, so the first card is never falsely shown as
 * selected.
 */
public final class ThemeSelection {
    private ThemeSelection() {
    }

    public static int initialCursor(List<ThemePreset> group, @Nullable ThemePreset applied) {
        return applied == null ? -1 : group.indexOf(applied);
    }

    public static int move(int cursor, int delta, int size) {
        if (size <= 0) {
            return -1;
        }
        if (cursor < 0) {
            return delta > 0 ? 0 : size - 1;
        }
        return Math.floorMod(cursor + delta, size);
    }
}
