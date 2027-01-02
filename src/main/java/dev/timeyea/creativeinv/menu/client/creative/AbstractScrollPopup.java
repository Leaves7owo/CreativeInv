package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared frame for centred modal scrollable popups: panel geometry, the panel
 * chrome (plate, texture, vanilla fallback) and the vertical scroll model
 * (clamping, row reveal, wheel handling and scrollbar drawing).
 *
 * <p>Subclasses own the list layout and input; this base only carries the
 * pieces both {@link ThemePicker} and {@link ChoicePicker} used to duplicate.</p>
 */
abstract class AbstractScrollPopup implements Popup {
    protected int x;
    protected int y;
    protected int w;
    protected int h;
    protected int listTop;
    protected int listBottom;
    protected int footerY;
    protected int contentHeight;
    protected int scroll;

    protected final int viewHeight() {
        return Math.max(0, this.listBottom - this.listTop);
    }

    protected final int maxScroll() {
        return Math.max(0, this.contentHeight - this.viewHeight());
    }

    protected final void clampScroll() {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
    }

    /** Scrolls the minimum needed to bring the given content-relative row into view. */
    protected final void ensureRowVisible(int top, int bottom) {
        if (top < this.scroll) {
            this.scroll = top;
        } else if (bottom > this.scroll + this.viewHeight()) {
            this.scroll = bottom - this.viewHeight();
        }
        this.clampScroll();
    }

    /** Draws the popup panel background, matching the active theme's chrome. */
    protected final void drawChrome(GuiGraphics g, Theme active, Palette chrome) {
        if (active.isVanilla()) {
            g.fill(this.x, this.y, this.x + this.w, this.y + this.h, chrome.bg());
            UiDraw.outline(g, this.x, this.y, this.w, this.h, chrome.borderStrong(), 0);
        } else {
            UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, chrome.surface(), chrome.borderStrong(), 0.6F, 1.0F);
        }
        UiDraw.panelTexture(g, this.x, this.y, this.w, this.h, 1.0F);
    }

    /** Draws the vertical scrollbar when the content overflows the list viewport. */
    protected final void drawScrollbar(GuiGraphics g, Theme active, Palette chrome) {
        if (this.maxScroll() <= 0) {
            return;
        }
        int viewH = this.viewHeight();
        int trackTop = this.listTop + ScrollbarPainter.TRACK_INSET;
        int trackSize = Math.max(0, viewH - ScrollbarPainter.TRACK_INSET * 2);
        ScrollbarGeometry.Thumb thumb = ScrollbarGeometry.thumbInTrack(trackTop, trackSize, viewH,
                this.contentHeight, this.scroll, ScrollbarPainter.MIN_THUMB);
        ScrollbarPainter.draw(g, active, chrome, this.x + this.w - 4, thumb.y(), thumb.size(), false, false);
    }

    /** Pixels scrolled per wheel notch. */
    protected abstract int scrollStep();

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!this.contains(mouseX, mouseY)) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(this.maxScroll(),
                this.scroll - (int)Math.round(scrollY * this.scrollStep())));
        return true;
    }

    @Override
    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.w && mouseY >= this.y && mouseY < this.y + this.h;
    }

    @Override
    public boolean isModal() {
        return true;
    }
}
