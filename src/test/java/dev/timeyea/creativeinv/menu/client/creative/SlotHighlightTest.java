package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.timeyea.creativeinv.core.theme.GridStyle;
import org.junit.jupiter.api.Test;

class SlotHighlightTest {
    @Test
    void borderedStylesKeepTheirFrameVisible() {
        assertEquals(new SlotHighlight.Box(0, 0, 18, 18), SlotHighlight.highlightBox(GridStyle.CHECKER));
        assertEquals(new SlotHighlight.Box(1, 1, 17, 17), SlotHighlight.highlightBox(GridStyle.SOLID));
        for (GridStyle style : new GridStyle[]{GridStyle.CARD, GridStyle.BEVEL}) {
            assertEquals(new SlotHighlight.Box(1, 1, 16, 16), SlotHighlight.highlightBox(style));
        }
    }

    @Test
    void hotbarColumnOnlyMatchesTheNineSlotRow() {
        assertEquals(-1, SlotHighlight.hotbarColumn(9.99, 20, 10, 10));
        assertEquals(0, SlotHighlight.hotbarColumn(10, 10, 10, 10));
        assertEquals(0, SlotHighlight.hotbarColumn(27.99, 27.99, 10, 10));
        assertEquals(1, SlotHighlight.hotbarColumn(28, 10, 10, 10));
        assertEquals(8, SlotHighlight.hotbarColumn(171.99, 27.99, 10, 10));
        assertEquals(-1, SlotHighlight.hotbarColumn(172, 10, 10, 10));
        assertEquals(-1, SlotHighlight.hotbarColumn(20, 28, 10, 10));
        assertEquals(-1, SlotHighlight.hotbarColumn(20, 9.99, 10, 10));
    }
}
