package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModGroupLabelsTest {
    @Test
    void singleTabWithLocalizedNameUsesIt() {
        assertTrue(ModGroupLabels.preferTabName(1, "麦考的门"));
        assertFalse(ModGroupLabels.preferTabName(2, "森罗物语：厨房"));
        assertFalse(ModGroupLabels.preferTabName(1, "  "));
        assertFalse(ModGroupLabels.preferTabName(1, null));
        assertFalse(ModGroupLabels.preferTabName(0, "麦考的门"));
    }

    @Test
    void fallbackPrefersModDisplayNameThenNamespace() {
        assertEquals("Macaw's Doors", ModGroupLabels.fallbackName("mcwdoors", "Macaw's Doors"));
        assertEquals("mcwdoors", ModGroupLabels.fallbackName("mcwdoors", "  "));
        assertEquals("mcwdoors", ModGroupLabels.fallbackName("mcwdoors", null));
    }
}
