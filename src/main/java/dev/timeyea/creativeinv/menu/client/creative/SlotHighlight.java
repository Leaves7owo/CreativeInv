package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.theme.GridStyle;

/** Geometry shared by the custom slot hover highlights. */
public final class SlotHighlight {
    public static final int SLOT = 18;
    public static final int HOTBAR_SLOTS = 9;

    /** Bounds of the hover fill in the 18x18 slot's own coordinate space. */
    public record Box(int x, int y, int width, int height) {
    }

    private SlotHighlight() {
    }

    /**
     * Checkerboard wells use the full slot. Bevel/card wells keep their 1px frame visible,
     * so the highlight covers their 16x16 inner area; solid wells have a 1px outer
     * separator around a 17x17 fill and highlight exactly that fill.
     */
    public static Box highlightBox(GridStyle style) {
        if (style == GridStyle.CHECKER) {
            return new Box(0, 0, SLOT, SLOT);
        }
        if (style == GridStyle.SOLID) {
            return new Box(1, 1, SLOT - 1, SLOT - 1);
        }
        return new Box(1, 1, SLOT - 2, SLOT - 2);
    }

    /** Column under the cursor in a 9-slot hotbar row, or -1 when outside it. */
    public static int hotbarColumn(double mouseX, double mouseY, int x, int y) {
        if (mouseX < x || mouseX >= x + (double)(HOTBAR_SLOTS * SLOT) || mouseY < y || mouseY >= y + (double)SLOT) {
            return -1;
        }
        return (int)((mouseX - x) / SLOT);
    }
}
