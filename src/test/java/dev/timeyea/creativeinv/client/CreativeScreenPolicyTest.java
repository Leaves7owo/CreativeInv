package dev.timeyea.creativeinv.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CreativeScreenPolicyTest {
    @Test
    void modesAreCreativeInvThenVanilla() {
        assertEquals(2, CreativeScreenPolicy.MODES.size());
        assertEquals(CreativeScreenPolicy.CREATIVEINV, CreativeScreenPolicy.MODES.get(0));
        assertEquals(CreativeScreenPolicy.VANILLA, CreativeScreenPolicy.MODES.get(1));
    }

    @Test
    void normalizeAcceptsVanillaCaseInsensitivelyAndTrims() {
        assertEquals(CreativeScreenPolicy.VANILLA, CreativeScreenPolicy.normalize("vanilla"));
        assertEquals(CreativeScreenPolicy.VANILLA, CreativeScreenPolicy.normalize("Vanilla"));
        assertEquals(CreativeScreenPolicy.VANILLA, CreativeScreenPolicy.normalize("  VANILLA  "));
    }

    @Test
    void unknownOrMissingModesFallBackToCreativeInv() {
        assertEquals(CreativeScreenPolicy.CREATIVEINV, CreativeScreenPolicy.normalize(null));
        assertEquals(CreativeScreenPolicy.CREATIVEINV, CreativeScreenPolicy.normalize(""));
        assertEquals(CreativeScreenPolicy.CREATIVEINV, CreativeScreenPolicy.normalize("huge"));
        assertEquals(CreativeScreenPolicy.CREATIVEINV, CreativeScreenPolicy.normalize("slate"));
    }

    @Test
    void creativeInvAllowsRoutingAndVanillaDisablesIt() {
        assertTrue(CreativeScreenPolicy.creativeInvEnabled("creativeinv"));
        assertTrue(CreativeScreenPolicy.creativeInvEnabled("slate"));
        assertTrue(CreativeScreenPolicy.creativeInvEnabled(null));
        assertTrue(CreativeScreenPolicy.creativeInvEnabled("unknown"));
        assertFalse(CreativeScreenPolicy.creativeInvEnabled("vanilla"));
        assertFalse(CreativeScreenPolicy.creativeInvEnabled("Vanilla"));
    }
}
