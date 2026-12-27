package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Skin;
import dev.timeyea.creativeinv.core.theme.SlotStyle;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.theme.ThemeGroups;
import dev.timeyea.creativeinv.core.theme.ThemePreset;
import dev.timeyea.creativeinv.core.theme.ThemeSelection;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Tabbed theme picker popup. The light/dark tabs are browsing groups only
 * (from {@link ThemeGroups}) and never persist a separate mode: the chosen
 * theme stays the single source of truth. Opening the picker selects the tab of
 * the current theme; each tab lists only its own group, keeping the popup
 * compact while still scrolling when more themes are added. Every card previews
 * its own palette, and clicking or pressing Enter applies the theme immediately.
 * The picker owns its geometry, scrolling and input handling, so any screen can
 * open it with {@code Popups.open(...)}.
 */
public final class ThemePicker implements Popup {
    private static final int PANEL_MAX_W = 320;
    private static final int CARD_H = 46;
    private static final int CARD_GAP = 6;
    private static final int TITLE_H = 26;
    private static final int TAB_H = 18;
    private static final int TAB_GAP = 4;
    private static final int TAB_BOTTOM_GAP = 6;
    private static final int LIST_PAD = 10;
    private static final int FOOT_H = 16;

    private static final class Card {
        final ThemePreset preset;
        final int index;
        final int column;
        final int top;

        Card(ThemePreset preset, int index, int column, int top) {
            this.preset = preset;
            this.index = index;
            this.column = column;
            this.top = top;
        }
    }

    private final Runnable onChange;
    private final List<ThemePreset> presets = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();
    private final int x;
    private final int y;
    private final int w;
    private final int h;
    private final int cardW;
    private final int tabW;
    private final int tabY;
    private final int listTop;
    private final int listBottom;
    private final int footerY;
    private int contentHeight;
    private int scroll;
    /** Keyboard/list cursor; -1 when the active tab has no focused card. */
    private int cursor;
    /** Index of the actually applied theme in the active tab, or -1. */
    private int appliedIndex;
    private boolean lightTab;

    public ThemePicker(@Nullable Runnable onChange) {
        this.onChange = onChange;
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        this.w = Math.min(PANEL_MAX_W, sw - 24);
        this.cardW = Math.max(40, (this.w - LIST_PAD * 2 - CARD_GAP) / 2);
        this.tabW = Math.max(30, (this.w - LIST_PAD * 2 - TAB_GAP) / 2);
        ThemePreset current = ThemePreset.byId(CreativeConfig.theme());
        this.lightTab = ThemeGroups.isLight(current);
        this.rebuild();
        int maxH = Math.max(96, Math.min(380, sh - 24));
        int wanted = TITLE_H + TAB_H + TAB_BOTTOM_GAP + this.contentHeight + 4 + FOOT_H;
        this.h = Math.max(96, Math.min(maxH, wanted));
        this.x = (sw - this.w) / 2;
        this.y = (sh - this.h) / 2;
        this.tabY = this.y + TITLE_H;
        this.listTop = this.tabY + TAB_H + TAB_BOTTOM_GAP;
        this.footerY = this.y + this.h - FOOT_H;
        this.listBottom = this.footerY - 2;
        this.ensureVisible();
    }

    /** Rebuilds the visible cards from the active browsing tab. */
    private void rebuild() {
        this.presets.clear();
        this.cards.clear();
        List<ThemePreset> group = this.lightTab ? ThemeGroups.light() : ThemeGroups.dark();
        for (int i = 0; i < group.size(); i++) {
            int row = i / 2;
            int column = i % 2;
            this.presets.add(group.get(i));
            this.cards.add(new Card(group.get(i), i, column, row * (CARD_H + CARD_GAP)));
        }
        int rows = (group.size() + 1) / 2;
        this.contentHeight = rows == 0 ? 0 : rows * CARD_H + (rows - 1) * CARD_GAP;
        ThemePreset current = ThemePreset.byId(CreativeConfig.theme());
        this.appliedIndex = this.presets.indexOf(current);
        this.cursor = ThemeSelection.initialCursor(this.presets, current);
        this.scroll = 0;
    }

    private void switchTab(boolean light) {
        if (this.lightTab == light) {
            return;
        }
        this.lightTab = light;
        this.rebuild();
        this.ensureVisible();
    }

    private int cardX(Card card) {
        return this.x + LIST_PAD + card.column * (this.cardW + CARD_GAP);
    }

    private int tabX(boolean light) {
        return this.x + LIST_PAD + (light ? 0 : this.tabW + TAB_GAP);
    }

    private int tabAt(double mouseX, double mouseY) {
        if (mouseY < this.tabY || mouseY >= this.tabY + TAB_H) {
            return -1;
        }
        int lightX = this.tabX(true);
        if (mouseX >= lightX && mouseX < lightX + this.tabW) {
            return 0;
        }
        int darkX = this.tabX(false);
        if (mouseX >= darkX && mouseX < darkX + this.tabW) {
            return 1;
        }
        return -1;
    }

    private int viewHeight() {
        return Math.max(0, this.listBottom - this.listTop);
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight - this.viewHeight());
    }

    private void clampScroll() {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
    }

    private void ensureVisible() {
        if (this.cursor < 0 || this.cursor >= this.cards.size()) {
            return;
        }
        int top = this.cards.get(this.cursor).top;
        int bottom = top + CARD_H;
        if (top < this.scroll) {
            this.scroll = top;
        } else if (bottom > this.scroll + this.viewHeight()) {
            this.scroll = bottom - this.viewHeight();
        }
        this.clampScroll();
    }

    private int cardAt(double mouseX, double mouseY) {
        if (mouseY < this.listTop || mouseY >= this.listBottom) {
            return -1;
        }
        int rel = (int)(mouseY - this.listTop) + this.scroll;
        for (Card card : this.cards) {
            if (rel >= card.top && rel < card.top + CARD_H) {
                int cx = this.cardX(card);
                if (mouseX >= cx && mouseX < cx + this.cardW) {
                    return card.index;
                }
            }
        }
        return -1;
    }

    private void moveSelection(int direction) {
        if (this.presets.isEmpty()) {
            return;
        }
        this.cursor = ThemeSelection.move(this.cursor, direction, this.presets.size());
        this.ensureVisible();
    }

    private void activate(ThemePreset preset) {
        UiSounds.click();
        CreativeConfig.storeTheme(preset.id());
        CreativeConfig.applyTheme();
        Popups.close(this);
        if (this.onChange != null) {
            this.onChange.run();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Theme active = Theme.current();
        Palette chrome = active.palette();
        Font font = UiDraw.font();
        if (active.isVanilla()) {
            g.fill(this.x, this.y, this.x + this.w, this.y + this.h, chrome.bg());
            UiDraw.outline(g, this.x, this.y, this.w, this.h, chrome.borderStrong(), 0);
         } else {
            UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, chrome.surface(), chrome.borderStrong(), 0.6F, 1.000F);
         }
         UiDraw.panelTexture(g, this.x, this.y, this.w, this.h, 1.0F);

         g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.config.theme.pick.title"), this.w - 20),
                this.x + LIST_PAD, this.y + 8, chrome.text(), active.textShadow());
        UiDraw.hline(g, this.x + 8, this.y + 22, this.w - 16, chrome.border());

        int hoveredTab = this.tabAt(mouseX, mouseY);
        this.drawTab(g, font, active, chrome, this.tabX(true), Component.translatable("creativeinv.config.theme.pick.light"),
                this.lightTab, hoveredTab == 0);
        this.drawTab(g, font, active, chrome, this.tabX(false), Component.translatable("creativeinv.config.theme.pick.dark"),
                !this.lightTab, hoveredTab == 1);

        int hovered = this.cardAt(mouseX, mouseY);
        int baseY = this.listTop - this.scroll;
        UiDraw.scissor(g, this.x + 4, this.listTop, this.w - 8, this.viewHeight());
        for (Card card : this.cards) {
            int cy = baseY + card.top;
            if (cy + CARD_H <= this.listTop || cy >= this.listBottom) {
                continue;
            }
            this.drawCard(g, font, active, chrome, card, this.cardX(card), cy,
                    card.index == hovered, card.index == this.cursor, card.index == this.appliedIndex);
        }
        UiDraw.unscissor(g);

        int max = this.maxScroll();
        if (max > 0) {
            int viewH = this.viewHeight();
            int trackTop = this.listTop + ScrollbarPainter.TRACK_INSET;
            int trackSize = Math.max(0, viewH - ScrollbarPainter.TRACK_INSET * 2);
            ScrollbarGeometry.Thumb thumb = ScrollbarGeometry.thumbInTrack(trackTop, trackSize, viewH,
                    this.contentHeight, this.scroll, ScrollbarPainter.MIN_THUMB);
            ScrollbarPainter.draw(g, active, chrome, this.x + this.w - 4, thumb.y(), thumb.size(), false, false);
        }

        g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.config.theme.pick.hint"), this.w - 20),
                this.x + LIST_PAD, this.footerY, chrome.textDim(), active.textShadow());
    }

    private void drawTab(GuiGraphics g, Font font, Theme active, Palette chrome, int tx, Component label,
            boolean selected, boolean hovered) {
        int radius = active.isVanilla() ? 0 : 3;
        int fill = selected ? chrome.surfaceActive() : hovered ? chrome.surfaceHover() : chrome.bg2();
        if (active.isVanilla()) {
            g.fill(tx, this.tabY, tx + this.tabW, this.tabY + TAB_H, fill);
            UiDraw.outline(g, tx, this.tabY, this.tabW, TAB_H,
                    selected ? chrome.accent() : hovered ? chrome.borderStrong() : chrome.border(), 0);
        } else {
            UiDraw.pixelRound(g, tx, this.tabY, this.tabW, TAB_H, fill, radius);
            UiDraw.outline(g, tx, this.tabY, this.tabW, TAB_H,
                    selected ? chrome.accent() : hovered ? chrome.borderStrong() : chrome.border(), radius);
        }
        var shown = UiDraw.truncate(label, this.tabW - 8);
        int labelX = tx + (this.tabW - font.width(shown)) / 2;
        g.drawString(font, shown, labelX, UiDraw.textY(this.tabY, TAB_H),
                selected ? chrome.text() : chrome.textMuted(), active.textShadow());
    }

    private void drawCard(GuiGraphics g, Font font, Theme active, Palette chrome, Card card, int cx, int cy,
            boolean hovered, boolean focused, boolean applied) {
        ThemePreset preset = card.preset;
        Palette p = preset.palette(Palette.DEFAULT_ACCENT);
        int radius = preset.skin() == Skin.VANILLA ? 0 : 3;
        int fill = applied ? p.surfaceActive() : (hovered || focused) ? p.surfaceHover() : p.bg();
        UiDraw.pixelRound(g, cx, cy, this.cardW, CARD_H, fill, radius);
        UiDraw.outline(g, cx, cy, this.cardW, CARD_H,
                applied ? chrome.accent() : (hovered || focused) ? p.borderStrong() : p.border(), radius);

        int pw = Math.min(44, Math.max(26, this.cardW / 3));
        int px = cx + 5;
        int py = cy + 5;
        int ph = CARD_H - 10;
        int previewRadius = preset.skin() == Skin.VANILLA ? 0 : 2;
        UiDraw.pixelRound(g, px, py, pw, ph, p.bg(), previewRadius);
        UiDraw.outline(g, px, py, pw, ph, p.border(), previewRadius);
        g.fill(px + 2, py + 2, px + 6, py + ph - 2, p.bg2());
        g.fill(px + 3, py + 4, px + 5, py + 6, p.accent());
        SlotStyle slots = preset.slotStyle(p, p);
        int well = Math.max(4, Math.min(9, (pw - 12) / 2));
        for (int i = 0; i < 2; i++) {
            int wx = px + 9 + i * (well + 2);
            int wy = py + 5;
            if (wx + well <= px + pw - 3) {
                g.fill(wx, wy, wx + well, wy + well, slots.fill());
                UiDraw.outline(g, wx, wy, well, well, slots.border(), 0);
            }
        }
        if (ph >= 20) {
            g.fill(px + 9, py + ph - 7, px + pw - 4, py + ph - 4, p.accent());
        }

        int tx = px + pw + 6;
        int right = cx + this.cardW - 5;
        int room = Math.max(10, right - tx - (applied ? 12 : 0));
        Component label = Component.translatable("creativeinv.config.theme." + preset.id());
        var shown = UiDraw.truncate(label, room);
        g.drawString(font, shown, tx, UiDraw.textY(cy, CARD_H), p.text(), active.textShadow());
        if (applied) {
            Icons.draw(g, Icon.CHECK, cx + this.cardW - 14, cy + 5, 8, chrome.accent());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return true;
        }
        if (!this.contains(mouseX, mouseY)) {
            return false;
        }
        int tab = this.tabAt(mouseX, mouseY);
        if (tab >= 0) {
            this.switchTab(tab == 0);
            return true;
        }
        int hit = this.cardAt(mouseX, mouseY);
        if (hit >= 0) {
            this.activate(this.presets.get(hit));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!this.contains(mouseX, mouseY)) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)Math.round(scrollY * 32.0)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            return false;
        }
        if (keyCode == 258) {
            this.switchTab(!this.lightTab);
            return true;
        }
        if (keyCode == 265) {
            this.moveSelection(-2);
            return true;
        }
        if (keyCode == 264) {
            this.moveSelection(2);
            return true;
        }
        if (keyCode == 263) {
            this.moveSelection(-1);
            return true;
        }
        if (keyCode == 262) {
            this.moveSelection(1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) {
            if (this.cursor >= 0 && this.cursor < this.presets.size()) {
                this.activate(this.presets.get(this.cursor));
            }
            return true;
        }
        return false;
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
