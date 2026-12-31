package dev.timeyea.creativeinv.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.reserveword.imblocker.common.IMManager;
import io.github.reserveword.imblocker.common.gui.FocusContainer;
import io.github.reserveword.imblocker.common.gui.FocusManager;
import io.github.reserveword.imblocker.common.gui.MinecraftFocusableWidget;
import io.github.reserveword.imblocker.common.gui.Point;
import io.github.reserveword.imblocker.common.gui.Rectangle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ImBlockerFocusTest {
    private static final class TestTarget implements ImBlockerFocus.Target {
        boolean renderable = true;
        double x = 10.0;
        double y = 20.0;
        double width = 100.0;
        double height = 16.0;
        double caretX = 30.0;
        double caretY = 5.0;
        int fontHeight = 9;

        @Override
        public boolean isRenderable() {
            return this.renderable;
        }

        @Override
        public double x() {
            return this.x;
        }

        @Override
        public double y() {
            return this.y;
        }

        @Override
        public double width() {
            return this.width;
        }

        @Override
        public double height() {
            return this.height;
        }

        @Override
        public double caretX() {
            return this.caretX;
        }

        @Override
        public double caretY() {
            return this.caretY;
        }

        @Override
        public int fontHeight() {
            return this.fontHeight;
        }
    }

    @BeforeEach
    void reset() {
        FocusContainer.MINECRAFT.clearFocus();
        FocusContainer.MINECRAFT.requestCount = 0;
        FocusContainer.MINECRAFT.removeCount = 0;
        FocusContainer.MINECRAFT.setGuiScaleFactor(2.0);
        FocusManager.setWindowPixelDensity(1.0);
        FocusManager.setFocusOwner(null);
        IMManager.updateCaretCalls = 0;
    }

    @Test
    void requestBlursAndReportsTargetBoundsToImBlocker() {
        TestTarget target = new TestTarget();
        ImBlockerFocus.Handle handle = ImBlockerFocus.attach(target);

        assertTrue(handle.isRequested() == false);
        handle.sync(true);
        handle.sync(true);

        assertTrue(handle.isRequested());
        assertEquals(1, FocusContainer.MINECRAFT.requestCount);
        assertNotNull(FocusContainer.MINECRAFT.getFocusedWidget());
        MinecraftFocusableWidget widget =
                (MinecraftFocusableWidget) FocusContainer.MINECRAFT.getFocusedWidget();
        assertSame(widget, FocusManager.getFocusOwner());
        assertTrue(widget.isTrulyFocused());
        assertTrue(widget.isRenderable());
        assertEquals(2.0, widget.getGuiScale());
        assertEquals(9, widget.getFontHeight());

        Rectangle bounds = widget.getBoundsAbs();
        assertEquals(20, bounds.x());
        assertEquals(40, bounds.y());
        assertEquals(200, bounds.width());
        assertEquals(32, bounds.height());
        Point caret = widget.getCaretPos();
        assertEquals(60, caret.x());
        assertEquals(10, caret.y());

        target.caretX = 45.0;
        handle.caretMoved();
        assertEquals(1, IMManager.updateCaretCalls);
        assertEquals(90, widget.getCaretPos().x());

        target.renderable = false;
        assertFalse(widget.isRenderable());

        handle.blur();
        handle.blur();
        assertFalse(handle.isRequested());
        assertEquals(1, FocusContainer.MINECRAFT.removeCount);
        assertEquals(null, FocusContainer.MINECRAFT.getFocusedWidget());
        assertSame(FocusContainer.MINECRAFT, FocusManager.getFocusOwner());
    }

    @Test
    void caretUpdatesAreIgnoredBeforeAFocusRequest() {
        ImBlockerFocus.Handle handle = ImBlockerFocus.attach(new TestTarget());
        handle.caretMoved();
        assertEquals(0, IMManager.updateCaretCalls);
        handle.sync(false);
        assertFalse(handle.isRequested());
        assertEquals(0, FocusContainer.MINECRAFT.removeCount);
    }
}
