package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.gfx.ThemeTextures;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.SlotStyle;
import dev.timeyea.creativeinv.core.theme.SurfaceTexture;
import dev.timeyea.creativeinv.core.theme.TexturePreviewGeometry;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.theme.ThemePreset;
import dev.timeyea.creativeinv.core.theme.ThemeTextureDefaults;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Reusable modal list picker with a live preview per option. The picker only
 * returns the chosen id through its callback; storing the value, applying it
 * and refreshing layouts stay with the caller. Grid-style and surface-texture
 * pickers are built from this same class so both axes share one presentation
 * and input model.
 *
 * <p>Two layouts share that model: {@link #gridStyles} uses the compact row
 * layout, while {@link #surfaceTextures} enables a larger detail preview above
 * the list and integer-scaled whole-tile previews, so subtle patterns can be
 * compared without fractional sampling or cropped tiles.</p>
 */
public final class ChoicePicker implements Popup {
    @FunctionalInterface
    public interface Preview {
        void draw(GuiGraphics g, int x, int y, int w, int h, int scale, Theme theme);
    }

    public record Option(String id, Component label, Preview preview) {
    }

    private record Spec(int maxW, int rowH, int previewW, boolean detail, int maxPanelH) {
    }

    private static final int HEAD_H = 26;
    private static final int FOOT_H = 16;
    private static final int PAD = 6;
    private static final Spec COMPACT = new Spec(250, 34, 44, false, 380);
    private static final Spec TEXTURED = new Spec(280, 44, TexturePreviewGeometry.ROW_PREVIEW_WIDTH, true, 420);

    private final Component title;
    private final List<Option> options;
    private final Consumer<String> onPick;
    private final Spec spec;
    private final int x;
    private final int y;
    private final int w;
    private final int h;
    private final int listTop;
    private final int listBottom;
    private final int footerY;
    private final int contentHeight;
    private final int detailX;
    private final int detailY;
    private final int detailW;
    private final int detailH;
    private int scroll;
    private int selected;

    public ChoicePicker(Component title, List<Option> options, String selectedId, @Nullable Consumer<String> onPick) {
        this(title, options, selectedId, onPick, COMPACT);
    }

    private ChoicePicker(Component title, List<Option> options, String selectedId, @Nullable Consumer<String> onPick,
            Spec spec) {
        this.title = title;
        this.options = List.copyOf(options);
        this.onPick = onPick;
        this.spec = spec;
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        this.w = Math.min(spec.maxW(), sw - 24);
        this.detailW = spec.detail() ? TexturePreviewGeometry.detailWidth(this.w - PAD * 2) : 0;
        this.detailH = this.detailW > 0 ? TexturePreviewGeometry.detailHeight() : 0;
        this.contentHeight = this.options.size() * spec.rowH();
        int detailBlock = this.detailH > 0 ? this.detailH + 7 : 0;
        int maxH = Math.max(96, Math.min(spec.maxPanelH(), sh - 24));
        int wanted = HEAD_H + detailBlock + this.contentHeight + FOOT_H + 8;
        this.h = Math.max(96, Math.min(maxH, wanted));
        this.x = (sw - this.w) / 2;
        this.y = (sh - this.h) / 2;
        this.detailX = this.x + (this.w - this.detailW) / 2;
        this.detailY = this.y + HEAD_H + 2;
        this.listTop = this.y + HEAD_H + detailBlock;
        this.footerY = this.y + this.h - FOOT_H;
        this.listBottom = this.footerY - 2;
        int current = 0;
        for (int i = 0; i < this.options.size(); i++) {
            if (this.options.get(i).id().equals(selectedId)) {
                current = i;
                break;
            }
        }
        this.selected = current;
        this.ensureVisible();
    }

    /**
     * Slot-style picker. The preview uses the current theme's slot layer, with the
     * candidate style applied, so only the shape differs between options.
     */
    public static ChoicePicker gridStyles(Consumer<String> onPick) {
        List<Option> options = new ArrayList<>();
        for (String id : CreativeConfig.GRID_STYLES) {
            options.add(new Option(id, Component.translatable("creativeinv.config.grid." + id),
                    (g, x, y, w, h, scale, theme) -> drawGridPreview(g, id, x, y, w, h)));
        }
        return new ChoicePicker(Component.translatable("creativeinv.config.grid.pick.title"), options,
                CreativeConfig.gridStyle(), onPick, COMPACT);
    }

    /**
     * Surface-texture picker. AUTO previews the current theme's recommended
     * pattern, while explicit patterns are previewed with the current palette.
     * Rows show two whole tiles; the detail area above the list shows whole tiles
     * at an integer zoom for the hovered (or selected) option.
     */
    public static ChoicePicker surfaceTextures(Consumer<String> onPick) {
        List<Option> options = new ArrayList<>();
        for (String id : CreativeConfig.SURFACE_TEXTURES) {
            options.add(new Option(id, Component.translatable("creativeinv.config.texture." + id),
                    (g, x, y, w, h, scale, theme) -> drawTexturePreview(g, id, x, y, w, h, scale, theme)));
        }
        return new ChoicePicker(Component.translatable("creativeinv.config.texture.pick.title"), options,
                CreativeConfig.surfaceTexture(), onPick, TEXTURED);
    }

    private static void drawGridPreview(GuiGraphics g, String styleId, int x, int y, int w, int h) {
        Theme active = Theme.current();
        Palette chrome = active.palette();
        Palette container = active.containerPalette();
        ThemePreset preset = ThemePreset.byId(CreativeConfig.theme());
        GridStyle style = GridStyle.byId(styleId);
        SlotStyle base = preset.slotStyle(chrome, container);
        SlotStyle slots = base.withGrid(style, preset.checkerStyle(chrome, container));
        boolean solid = style == GridStyle.SOLID;
        int cell = Math.max(4, Math.min((h - 2) / 2, (w - 2) / 2) - (solid ? 0 : 1));
        int gap = solid ? 0 : 2;
        int total = cell * 2 + gap;
        int ox = x + (w - total) / 2;
        int oy = y + (h - total) / 2;
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                int sx = ox + col * (cell + gap);
                int sy = oy + row * (cell + gap);
                boolean alternate = ((row + col) & 1) != 0;
                int radius = Math.min(1, cell / 8);
                switch (style) {
                    case CHECKER -> g.fill(sx, sy, sx + cell, sy + cell, slots.fill(alternate));
                    case CARD -> UiDraw.pixelRound(g, sx, sy, cell, cell, slots.fill(), radius);
                    case BEVEL -> {
                        g.fill(sx, sy, sx + cell, sy + cell, slots.fill());
                        g.fill(sx, sy, sx + cell, sy + 1, slots.bevelDark());
                        g.fill(sx, sy, sx + 1, sy + cell, slots.bevelDark());
                        g.fill(sx, sy + cell - 1, sx + cell, sy + cell, slots.bevelLight());
                        g.fill(sx + cell - 1, sy, sx + cell, sy + cell, slots.bevelLight());
                    }
                    default -> g.fill(sx, sy, sx + cell, sy + cell, slots.fill());
                }
            }
        }
        if (solid) {
            int border = slots.border();
            UiDraw.outline(g, ox, oy, total, total, border, 0);
            g.fill(ox + cell, oy, ox + cell + 1, oy + total, border);
            g.fill(ox, oy + cell, ox + total, oy + cell + 1, border);
        }
    }

    private static void drawTexturePreview(GuiGraphics g, String surfaceId, int x, int y, int w, int h, int scale,
            Theme theme) {
        ThemePreset preset = ThemePreset.byId(CreativeConfig.theme());
        Palette palette = theme.palette();
        SurfaceTexture surface = SurfaceTexture.byId(surfaceId);
        SurfaceTexture pattern = surface == SurfaceTexture.AUTO ? ThemeTextureDefaults.recommend(preset) : surface;
        ThemeTextures.preview(g, pattern, palette, x, y, w, h, scale);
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
        if (this.selected < 0 || this.selected >= this.options.size()) {
            return;
        }
        int top = this.selected * this.spec.rowH();
        int bottom = top + this.spec.rowH();
        if (top < this.scroll) {
            this.scroll = top;
        } else if (bottom > this.scroll + this.viewHeight()) {
            this.scroll = bottom - this.viewHeight();
        }
        this.clampScroll();
    }

    private int optionAt(double mouseX, double mouseY) {
        if (mouseX < this.x + PAD || mouseX >= this.x + this.w - PAD
                || mouseY < this.listTop || mouseY >= this.listBottom) {
            return -1;
        }
        int rel = (int)(mouseY - this.listTop) + this.scroll;
        if (rel < 0 || rel >= this.contentHeight) {
            return -1;
        }
        return rel / this.spec.rowH();
    }

    private void moveSelection(int direction) {
        if (this.options.isEmpty()) {
            return;
        }
        this.selected = Math.floorMod(this.selected + direction, this.options.size());
        this.ensureVisible();
    }

    private void activate(Option option) {
        UiSounds.click();
        Popups.close(this);
        if (this.onPick != null) {
            this.onPick.accept(option.id());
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
            UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, chrome.surface(), chrome.borderStrong(), 0.6F, 1.0F);
         }
         UiDraw.panelTexture(g, this.x, this.y, this.w, this.h, 1.0F);
         g.drawString(font, UiDraw.truncate(this.title, this.w - 20), this.x + 10, this.y + 8,
                chrome.text(), active.textShadow());
        UiDraw.hline(g, this.x + 8, this.y + 22, this.w - 16, chrome.border());

        int hovered = this.optionAt(mouseX, mouseY);
        this.drawDetail(g, active, chrome, hovered);

        int baseY = this.listTop - this.scroll;
        UiDraw.scissor(g, this.x + 4, this.listTop, this.w - 8, this.viewHeight());
        for (int i = 0; i < this.options.size(); i++) {
            int ry = baseY + i * this.spec.rowH();
            if (ry + this.spec.rowH() <= this.listTop || ry >= this.listBottom) {
                continue;
            }
            this.drawOption(g, font, active, chrome, this.options.get(i), i, this.x + PAD, ry,
                    this.w - PAD * 2, this.spec.rowH() - 4, i == hovered, i == this.selected);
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
        g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.config.pick.hint"), this.w - 20),
                this.x + 10, this.footerY, chrome.textDim(), active.textShadow());
    }

    private void drawDetail(GuiGraphics g, Theme active, Palette p, int hovered) {
        if (this.detailH <= 0 || this.options.isEmpty()) {
            return;
        }
        int focus = hovered >= 0 && hovered < this.options.size() ? hovered : this.selected;
        if (focus < 0 || focus >= this.options.size()) {
            return;
        }
        g.fill(this.detailX - 1, this.detailY - 1, this.detailX + this.detailW + 1,
                this.detailY + this.detailH + 1, p.bg2());
        this.options.get(focus).preview().draw(g, this.detailX, this.detailY, this.detailW, this.detailH,
                TexturePreviewGeometry.DETAIL_SCALE, active);
        UiDraw.outline(g, this.detailX - 1, this.detailY - 1, this.detailW + 2, this.detailH + 2,
                p.borderStrong(), active.isVanilla() ? 0 : 1);
    }

    private void drawOption(GuiGraphics g, Font font, Theme active, Palette p, Option option, int index,
            int cx, int cy, int cw, int ch, boolean hovered, boolean selected) {
        int radius = active.isVanilla() ? 0 : 3;
        int fill = selected ? p.surfaceActive() : hovered ? p.surfaceHover() : p.bg();
        if (active.isVanilla()) {
            g.fill(cx, cy, cx + cw, cy + ch, fill);
            UiDraw.outline(g, cx, cy, cw, ch, selected ? p.borderStrong() : p.border(), 0);
        } else {
            UiDraw.pixelRound(g, cx, cy, cw, ch, fill, radius);
            UiDraw.outline(g, cx, cy, cw, ch, selected ? p.accent() : hovered ? p.borderStrong() : p.border(), radius);
        }
        int pw = this.spec.previewW();
        int ph = Math.max(8, ch - 8);
        int px = cx + 4;
        int py = cy + (ch - ph) / 2;
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, p.bg2());
        option.preview().draw(g, px, py, pw, ph, TexturePreviewGeometry.ROW_PREVIEW_SCALE, active);
        UiDraw.outline(g, px - 1, py - 1, pw + 2, ph + 2, p.borderStrong(), active.isVanilla() ? 0 : 1);

        int tx = px + pw + 7;
        int right = cx + cw - 6 - (selected ? 12 : 0);
        int room = Math.max(10, right - tx);
        var label = UiDraw.truncate(option.label(), room);
        g.drawString(font, label, tx, UiDraw.textY(cy, ch), selected ? p.text() : p.textMuted(), active.textShadow());
        if (selected) {
            Icons.draw(g, Icon.CHECK, cx + cw - 14, cy + (ch - 8) / 2, 8, p.accent());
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
        int hit = this.optionAt(mouseX, mouseY);
        if (hit >= 0 && hit < this.options.size()) {
            this.activate(this.options.get(hit));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!this.contains(mouseX, mouseY)) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(this.maxScroll(),
                this.scroll - (int)Math.round(scrollY * this.spec.rowH())));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            return false;
        }
        if (keyCode == 265 || keyCode == 263) {
            this.moveSelection(-1);
            return true;
        }
        if (keyCode == 264 || keyCode == 262) {
            this.moveSelection(1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) {
            if (this.selected >= 0 && this.selected < this.options.size()) {
                this.activate(this.options.get(this.selected));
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
