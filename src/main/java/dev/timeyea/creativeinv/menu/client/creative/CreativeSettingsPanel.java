package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * In-game settings panel opened from the "Settings" entry at the bottom of the
 * creative screen sidebar. Renders on top of the creative screen and keeps every
 * change live: the callback re-runs the screen layout after a value changes.
 *
 * <p>The panel geometry scales with the selected creative panel size preset
 * (auto / medium / small) so the dialog stays proportional to the panel behind it.</p>
 */
public final class CreativeSettingsPanel {
   private static final int ROWS = CreativeSettingsLayout.ROWS;
   private static final int ROW_THEME = CreativeSettingsLayout.ROW_THEME;
   private static final int ROW_GRID = CreativeSettingsLayout.ROW_GRID;
   private static final int ROW_TEXTURE = CreativeSettingsLayout.ROW_TEXTURE;
   private static final int ROW_PANEL = CreativeSettingsLayout.ROW_PANEL;
   private static final int ROW_PANEL_COLS = CreativeSettingsLayout.ROW_PANEL_COLS;
   private static final int ROW_PANEL_ROWS = CreativeSettingsLayout.ROW_PANEL_ROWS;
   private static final int ROW_CELL = CreativeSettingsLayout.ROW_CELL;
   private static final int ROW_SIDEBAR = CreativeSettingsLayout.ROW_SIDEBAR;
   private static final int ROW_SIDEBAR_WIDTH = CreativeSettingsLayout.ROW_SIDEBAR_WIDTH;
   private static final int ROW_SCREEN = CreativeSettingsLayout.ROW_SCREEN;

   private final Runnable onChange;
   @Nullable
   private final Runnable onClose;
   private boolean open;
   private boolean draggingCell;
   private boolean draggingSidebarWidth;
   private boolean draggingPanelCols;
   private boolean draggingPanelRows;

   public CreativeSettingsPanel(Runnable onChange) {
      this(onChange, null);
   }

   public CreativeSettingsPanel(Runnable onChange, @Nullable Runnable onClose) {
      this.onChange = onChange;
      this.onClose = onClose;
   }

   public boolean isOpen() {
      return this.open;
   }

   public void open() {
      this.open = true;
      this.draggingCell = false;
      this.draggingSidebarWidth = false;
      this.draggingPanelCols = false;
      this.draggingPanelRows = false;
   }

   public void close() {
        this.open = false;
        this.draggingCell = false;
        this.draggingSidebarWidth = false;
        this.draggingPanelCols = false;
        this.draggingPanelRows = false;
        CreativeConfig.flush();
   }

   private void dismiss() {
      this.close();
      if (this.onClose != null) {
         this.onClose.run();
      }
   }

   private float scale() {
      return 1.0F;
   }

   private int panelW() {
      return CreativeSettingsLayout.panelW(this.scale());
   }

   private int headH() {
      return CreativeSettingsLayout.headH(this.scale());
   }

   private int rowH(int height) {
      return CreativeSettingsLayout.rowH(height, this.scale());
   }

   private int footH() {
      return CreativeSettingsLayout.footH(this.scale());
   }

   private int pad() {
      return CreativeSettingsLayout.pad(this.scale());
   }

   private int labelW() {
      return CreativeSettingsLayout.labelW(this.scale());
   }

   private int segH() {
      return CreativeSettingsLayout.segH(this.scale());
   }

   private int valueW() {
      return CreativeSettingsLayout.valueW(this.scale());
   }

   private int panelH(int height) {
      return CreativeSettingsLayout.panelH(height, this.scale());
   }

   private int panelX(int width) {
      return CreativeSettingsLayout.panelX(width, this.scale());
   }

   private int panelY(int height) {
      return CreativeSettingsLayout.panelY(height, this.scale());
   }

   private int rowY(int row, int height) {
      return CreativeSettingsLayout.rowY(row, height, this.scale());
   }

   private int controlX(int width) {
      return CreativeSettingsLayout.controlX(width, this.scale());
   }

   private int controlW() {
      return CreativeSettingsLayout.controlW(this.scale());
   }

   private int footerY(int height) {
      return CreativeSettingsLayout.footerY(height, this.scale());
   }

   private Rect segmentRect(int row, int index, int count, int width, int height) {
      return CreativeSettingsLayout.segmentRect(row, index, count, width, height, this.scale());
   }

   private Rect closeRect(int width, int height) {
      return CreativeSettingsLayout.closeRect(width, height, this.scale());
   }

   private Rect resetRect(int width, int height) {
      Component label = Component.translatable("creativeinv.config.reset");
      int w = Math.max(28, UiDraw.font().width(label) + this.footerPadH() * 2);
      return CreativeSettingsLayout.footerButton(width, height, this.scale(), w, false);
   }

   private Rect doneRect(int width, int height) {
      Component label = Component.translatable("creativeinv.config.close");
      int w = Math.max(28, UiDraw.font().width(label) + this.footerPadH() * 2);
      return CreativeSettingsLayout.footerButton(width, height, this.scale(), w, true);
   }

   private int footerPadH() {
      return CreativeSettingsLayout.footerPadH(this.scale());
   }

   private Rect sliderTrack(int row, int width, int height) {
      return CreativeSettingsLayout.sliderTrack(row, width, height, this.scale());
   }

   /// Fixed-width stepper geometry: the plate spans the whole control column and
   /// the arrow hit targets stay anchored at both ends, so they never move when
   /// the option label changes length. The swatch/label/chevron group is centred
   /// inside the plate.
   private Stepper stepper(int row, int width, int height, Component rawLabel, boolean withSwatch) {
      Rect control = this.segmentRect(row, 0, 1, width, height);
      Font font = UiDraw.font();
      int arrow = Math.min(14, Math.max(10, control.h));
      int gap = 4;
      int swatch = withSwatch ? 10 : 0;
      int chevron = 8;
      int centerFixed = swatch + (withSwatch ? 4 : 0) + 4 + chevron;
      int maxLabel = Math.max(10, control.w - arrow * 2 - gap * 2 - centerFixed - 8);
      FormattedCharSequence shown = UiDraw.truncate(rawLabel, maxLabel);
      int labelW = font.width(shown);
      int totalCenter = centerFixed + labelW;
      int start = control.x + Math.max(arrow + gap, (control.w - totalCenter) / 2);
      int maxStart = control.x + control.w - arrow - gap - totalCenter;
      if (start > maxStart) {
         start = maxStart;
      }
      int cursor = start;
      Rect sw = new Rect(0, 0, 0, 0);
      if (withSwatch) {
         sw = new Rect(cursor, control.y + (control.h - 10) / 2, 10, 10);
         cursor += 10 + 4;
      }
      int textX = cursor;
      cursor += labelW;
      cursor += 4;
      Rect chev = new Rect(cursor, control.y + (control.h - 8) / 2, 8, 8);
      Rect prev = new Rect(control.x, control.y, arrow, control.h);
      Rect next = new Rect(control.x + control.w - arrow, control.y, arrow, control.h);
      Rect plate = control;
      return new Stepper(control, plate, prev, next, sw, chev, shown, textX);
   }

   private void changed() {
      if (this.onChange != null) {
         this.onChange.run();
      }
   }

   private int sliderValue(double mouseX, int row, int min, int max, int width, int height) {
      return CreativeSettingsLayout.sliderValue(mouseX, row, min, max, width, height, this.scale());
   }

   private int cellValue(double mouseX, int width, int height) {
      return CreativeConfig.normalizeCell(this.sliderValue(mouseX, ROW_CELL, CreativeLayout.CELL_MIN,
            CreativeLayout.CELL_MAX, width, height));
   }

   private int sidebarWidthValue(double mouseX, int width, int height) {
      return CreativeLayout.clampExplicitSidebarWidth(this.sliderValue(mouseX, ROW_SIDEBAR_WIDTH,
            CreativeLayout.SIDE_WIDTH_MIN, CreativeLayout.SIDE_WIDTH_MAX, width, height));
   }

    private void applyCell(double mouseX, int width, int height) {
       if (CreativeConfig.previewCellSize(this.cellValue(mouseX, width, height))) {
          this.changed();
       }
    }

   private void applySidebarWidth(double mouseX, int width, int height) {
       if (CreativeConfig.previewSidebarWidth(this.sidebarWidthValue(mouseX, width, height))) {
          this.changed();
       }
   }

   private int panelColsValue(double mouseX, int width, int height) {
      int position = this.sliderValue(mouseX, ROW_PANEL_COLS, 0, CreativeSettingsLayout.COLS_SLIDER_MAX,
            width, height);
      return CreativeSettingsLayout.sliderToCols(position);
   }

   private int panelRowsValue(double mouseX, int width, int height) {
      int position = this.sliderValue(mouseX, ROW_PANEL_ROWS, 0, CreativeSettingsLayout.ROWS_SLIDER_MAX,
            width, height);
      return CreativeSettingsLayout.sliderToRows(position);
   }

   private void applyPanelCols(double mouseX, int width, int height) {
      if (CreativeConfig.previewPanelCols(this.panelColsValue(mouseX, width, height))) {
         this.changed();
      }
   }

   private void applyPanelRows(double mouseX, int width, int height) {
      if (CreativeConfig.previewPanelRows(this.panelRowsValue(mouseX, width, height))) {
         this.changed();
      }
   }

   /** Releases a slider drag, persisting the previewed values once. */
   private void finishDrag() {
       boolean hadDrag = this.draggingCell || this.draggingSidebarWidth
             || this.draggingPanelCols || this.draggingPanelRows;
       this.draggingCell = false;
       this.draggingSidebarWidth = false;
       this.draggingPanelCols = false;
       this.draggingPanelRows = false;
       if (hadDrag) {
          CreativeConfig.flushDisplay();
       }
    }

   public boolean mouseClicked(double mouseX, double mouseY, int button, int width, int height) {
      if (!this.open) {
         return false;
      }
      if (button != 0) {
         return true;
      }
      if (this.closeRect(width, height).hit(mouseX, mouseY) || this.doneRect(width, height).hit(mouseX, mouseY)) {
         this.dismiss();
         return true;
      }
      if (this.resetRect(width, height).hit(mouseX, mouseY)) {
         CreativeConfig.resetDisplay();
         this.changed();
         return true;
      }

      Stepper themeStep = this.stepper(ROW_THEME, width, height,
            Component.translatable("creativeinv.config.theme." + CreativeConfig.theme()), true);
      if (themeStep.control().hit(mouseX, mouseY)) {
         int delta = themeStep.prev().hit(mouseX, mouseY) ? -1 : themeStep.next().hit(mouseX, mouseY) ? 1 : 0;
         if (delta != 0) {
            List<String> themes = CreativeConfig.THEMES;
            int index = Math.max(0, themes.indexOf(CreativeConfig.theme()));
            String next = themes.get((index + delta + themes.size()) % themes.size());
            CreativeConfig.storeTheme(next);
            CreativeConfig.applyTheme();
            this.changed();
         } else {
            Popups.open(new ThemePicker(this.onChange));
         }
         return true;
      }

      Stepper gridStep = this.stepper(ROW_GRID, width, height,
            Component.translatable("creativeinv.config.grid." + CreativeConfig.gridStyle()), false);
      if (gridStep.control().hit(mouseX, mouseY)) {
         int delta = gridStep.prev().hit(mouseX, mouseY) ? -1 : gridStep.next().hit(mouseX, mouseY) ? 1 : 0;
         if (delta != 0) {
            List<String> styles = CreativeConfig.GRID_STYLES;
            int index = Math.max(0, styles.indexOf(CreativeConfig.gridStyle()));
            String next = styles.get((index + delta + styles.size()) % styles.size());
            CreativeConfig.storeGridStyle(next);
            CreativeConfig.applyTheme();
            this.changed();
         } else {
            Popups.open(ChoicePicker.gridStyles(style -> {
               CreativeConfig.storeGridStyle(style);
               CreativeConfig.applyTheme();
               this.changed();
            }));
         }
         return true;
      }

      Stepper textureStep = this.stepper(ROW_TEXTURE, width, height,
            Component.translatable("creativeinv.config.texture." + CreativeConfig.surfaceTexture()), false);
      if (textureStep.control().hit(mouseX, mouseY)) {
         int delta = textureStep.prev().hit(mouseX, mouseY) ? -1 : textureStep.next().hit(mouseX, mouseY) ? 1 : 0;
         if (delta != 0) {
            List<String> textures = CreativeConfig.SURFACE_TEXTURES;
            int index = Math.max(0, textures.indexOf(CreativeConfig.surfaceTexture()));
            String next = textures.get((index + delta + textures.size()) % textures.size());
            CreativeConfig.storeSurfaceTexture(next);
            CreativeConfig.applyTheme();
            this.changed();
         } else {
            Popups.open(ChoicePicker.surfaceTextures(texture -> {
               CreativeConfig.storeSurfaceTexture(texture);
               CreativeConfig.applyTheme();
               this.changed();
            }));
         }
         return true;
      }

      for (int i = 0; i < 2; i++) {
         if (this.segmentRect(ROW_SIDEBAR, i, 2, width, height).hit(mouseX, mouseY)) {
            boolean collapsed = i == 1;
            if (collapsed != CreativeConfig.sidebarCollapsed()) {
               CreativeConfig.storeSidebarCollapsed(collapsed);
               this.changed();
            }
            return true;
         }
      }

      List<CreativeLayout.PanelPreset> presets = CreativeConfig.panelPresets();
      for (int i = 0; i < presets.size(); i++) {
         if (this.segmentRect(ROW_PANEL, i, presets.size(), width, height).hit(mouseX, mouseY)) {
            if (CreativeConfig.storePanelPreset(i)) {
               this.changed();
            }
            return true;
         }
      }

      List<String> screens = CreativeConfig.SCREENS;
      for (int i = 0; i < screens.size(); i++) {
         if (this.segmentRect(ROW_SCREEN, i, screens.size(), width, height).hit(mouseX, mouseY)) {
            CreativeConfig.storeScreenMode(screens.get(i));
            this.changed();
            return true;
         }
      }

      int sideRy = this.rowY(ROW_SIDEBAR_WIDTH, height);
      Rect sideTrack = this.sliderTrack(ROW_SIDEBAR_WIDTH, width, height);
      if (mouseX >= sideTrack.x - 8 && mouseX < sideTrack.x + sideTrack.w + 8 && mouseY >= sideRy
            && mouseY < sideRy + this.rowH(height)) {
         this.draggingSidebarWidth = true;
         this.applySidebarWidth(mouseX, width, height);
         return true;
      }

      int ry = this.rowY(ROW_CELL, height);
      Rect track = this.sliderTrack(ROW_CELL, width, height);
      if (mouseX >= track.x - 8 && mouseX < track.x + track.w + 8 && mouseY >= ry
            && mouseY < ry + this.rowH(height)) {
         this.draggingCell = true;
         this.applyCell(mouseX, width, height);
         return true;
      }

      int colsRy = this.rowY(ROW_PANEL_COLS, height);
      Rect colsTrack = this.sliderTrack(ROW_PANEL_COLS, width, height);
      if (mouseX >= colsTrack.x - 8 && mouseX < colsTrack.x + colsTrack.w + 8 && mouseY >= colsRy
            && mouseY < colsRy + this.rowH(height)) {
         this.draggingPanelCols = true;
         this.applyPanelCols(mouseX, width, height);
         return true;
      }

      int rowsRy = this.rowY(ROW_PANEL_ROWS, height);
      Rect rowsTrack = this.sliderTrack(ROW_PANEL_ROWS, width, height);
      if (mouseX >= rowsTrack.x - 8 && mouseX < rowsTrack.x + rowsTrack.w + 8 && mouseY >= rowsRy
            && mouseY < rowsRy + this.rowH(height)) {
         this.draggingPanelRows = true;
         this.applyPanelRows(mouseX, width, height);
         return true;
      }
      return true;
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, int width, int height) {
      if (!this.open) {
         return false;
      }
      if (this.draggingCell && button == 0) {
         this.applyCell(mouseX, width, height);
      }
      if (this.draggingSidebarWidth && button == 0) {
         this.applySidebarWidth(mouseX, width, height);
      }
      if (this.draggingPanelCols && button == 0) {
         this.applyPanelCols(mouseX, width, height);
      }
      if (this.draggingPanelRows && button == 0) {
         this.applyPanelRows(mouseX, width, height);
      }
      return true;
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button, int width, int height) {
      if (!this.open) {
         return false;
      }
       this.finishDrag();
      return true;
   }

   public boolean mouseScrolled() {
      return this.open;
   }

   public boolean keyPressed(int key) {
      if (!this.open) {
         return false;
      }
      if (key == 256) {
         this.dismiss();
      }
      return true;
   }

   public void render(GuiGraphics g, Font font, int mouseX, int mouseY, int width, int height, int cols, int rows,
         int sidebarWidth) {
      if (!this.open) {
         return;
      }
      // GUI items are drawn at a positive z offset (vanilla renderItem uses ~150), so the
      // panel must be lifted above them or the depth-tested fills and text would be hidden.
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 400.0F);
      try {
         this.renderContent(g, font, mouseX, mouseY, width, height, cols, rows, sidebarWidth);
      } finally {
         g.pose().popPose();
      }
   }

   private void renderContent(GuiGraphics g, Font font, int mouseX, int mouseY, int width, int height, int cols, int rows,
         int sidebarWidth) {
      Theme theme = Theme.current();
      Palette p = theme.palette();
      boolean vanilla = theme.isVanilla();
      boolean shadow = theme.textShadow();
      int radius = theme.radius();
      int px = this.panelX(width);
      int py = this.panelY(height);
      int pw = this.panelW();
      int ph = this.panelH(height);
      int pad = this.pad();
      int head = this.headH();
      int text = p.text();
      int muted = p.textMuted();
      int rule = p.border();

      g.fill(0, 0, width, height, 0x90000000);
      if (!vanilla) {
         UiDraw.shadow(g, px, py, pw, ph, 1.0F);
      }
      UiDraw.floatingPanel(g, px, py, pw, ph, 1.0F);

      Component title = Component.translatable("creativeinv.config.title");
      g.drawString(font, UiDraw.truncate(title, pw - 2 * pad - 20), px + pad, py + (head - 9) / 2 + 1, text, shadow);
      UiDraw.hline(g, px + pad, py + head - 1, pw - 2 * pad, rule);

      Rect close = this.closeRect(width, height);
      boolean closeHover = close.hit(mouseX, mouseY);
      if (closeHover) {
         if (vanilla) {
            g.fill(close.x, close.y, close.x + close.w, close.y + close.h, p.surfaceHover());
         } else {
            UiDraw.pixelRound(g, close.x, close.y, close.w, close.h, p.surfaceHover(), radius);
         }
      }
      Icons.draw(g, Icon.CLOSE, close.x + 2, close.y + 2, 8, closeHover ? text : muted);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.theme"), px + pad, ROW_THEME, height, text, shadow);
      this.drawThemeControl(g, font, p, vanilla, radius, width, height, mouseX, mouseY);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.grid"), px + pad, ROW_GRID, height, text, shadow);
      this.drawGridControl(g, font, p, vanilla, radius, width, height, mouseX, mouseY);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.texture"), px + pad, ROW_TEXTURE, height, text, shadow);
      this.drawTextureControl(g, font, p, vanilla, radius, width, height, mouseX, mouseY);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.panel"), px + pad, ROW_PANEL, height, text, shadow);
      this.drawSegments(g, font, p, vanilla, radius, ROW_PANEL, panelLabels(),
            CreativeConfig.panelPresetIndex(), mouseX, mouseY, width, height);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.panel_cols"), px + pad,
            ROW_PANEL_COLS, height, text, shadow);
      int panelCols = CreativeConfig.panelCols();
      Component colsLabel = panelCols <= 0
            ? Component.translatable("creativeinv.config.value.auto")
            : Component.translatable("creativeinv.config.cols.value", panelCols);
      this.drawSlider(g, font, p, vanilla, radius, ROW_PANEL_COLS,
            CreativeSettingsLayout.colsToSlider(panelCols), 0, CreativeSettingsLayout.COLS_SLIDER_MAX,
            colsLabel, this.draggingPanelCols, width, height, mouseX, mouseY, text, shadow);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.panel_rows"), px + pad,
            ROW_PANEL_ROWS, height, text, shadow);
      int panelRows = CreativeConfig.panelRows();
      Component rowsLabel = panelRows <= 0
            ? Component.translatable("creativeinv.config.value.auto")
            : Component.translatable("creativeinv.config.rows.value", panelRows);
      this.drawSlider(g, font, p, vanilla, radius, ROW_PANEL_ROWS,
            CreativeSettingsLayout.rowsToSlider(panelRows), 0, CreativeSettingsLayout.ROWS_SLIDER_MAX,
            rowsLabel, this.draggingPanelRows, width, height, mouseX, mouseY, text, shadow);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.cell"), px + pad, ROW_CELL, height, text, shadow);
      int cell = CreativeConfig.cellSize();
      int percent = Math.round(cell * 100.0F / CreativeLayout.BASE_CELL);
      this.drawSlider(g, font, p, vanilla, radius, ROW_CELL, cell, CreativeLayout.CELL_MIN, CreativeLayout.CELL_MAX,
            Component.translatable("creativeinv.config.cell.value", cell, percent), this.draggingCell, width, height,
            mouseX, mouseY, text, shadow);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.sidebar"), px + pad, ROW_SIDEBAR, height, text, shadow);
      List<Component> sideLabels = new ArrayList<>();
      sideLabels.add(Component.translatable("creativeinv.config.sidebar.expanded"));
      sideLabels.add(Component.translatable("creativeinv.config.sidebar.collapsed"));
      this.drawSegments(g, font, p, vanilla, radius, ROW_SIDEBAR, sideLabels, CreativeConfig.sidebarCollapsed() ? 1 : 0,
            mouseX, mouseY, width, height);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.sidebar_width"), px + pad,
            ROW_SIDEBAR_WIDTH, height, text, shadow);
      this.drawSlider(g, font, p, vanilla, radius, ROW_SIDEBAR_WIDTH, sidebarWidth, CreativeLayout.SIDE_WIDTH_MIN,
            CreativeLayout.SIDE_WIDTH_MAX,
            Component.translatable("creativeinv.config.sidebar_width.value", sidebarWidth),
            this.draggingSidebarWidth, width, height, mouseX, mouseY, text, shadow);

      this.drawLabel(g, font, Component.translatable("creativeinv.config.label.screen"), px + pad, ROW_SCREEN, height, text, shadow);
      this.drawSegments(g, font, p, vanilla, radius, ROW_SCREEN, screenLabels(),
            CreativeConfig.SCREENS.indexOf(CreativeConfig.screenMode()), mouseX, mouseY, width, height);

      int fy = this.footerY(height);
      UiDraw.hline(g, px + pad, fy, pw - 2 * pad, rule);

      Rect reset = this.resetRect(width, height);
      boolean resetHover = reset.hit(mouseX, mouseY);
      if (vanilla) {
         g.fill(reset.x, reset.y, reset.x + reset.w, reset.y + reset.h, resetHover ? p.surfaceHover() : p.surface());
         UiDraw.outline(g, reset.x, reset.y, reset.w, reset.h, p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, reset.x, reset.y, reset.w, reset.h, resetHover ? p.surfaceHover() : p.surface(), radius);
         UiDraw.outline(g, reset.x, reset.y, reset.w, reset.h, p.border(), radius);
      }
      Component resetLabel = Component.translatable("creativeinv.config.reset");
      var resetText = UiDraw.truncate(resetLabel, reset.w - 8);
      g.drawString(font, resetText, reset.x + (reset.w - font.width(resetText)) / 2, UiDraw.textY(reset.y, reset.h),
            resetHover ? text : muted, shadow);

      Rect done = this.doneRect(width, height);
      if (cols > 0 && rows > 0) {
         int summaryAvail = Math.max(10, done.x - (reset.x + reset.w) - 8);
         Component full = Component.translatable("creativeinv.config.summary", cols, cols * rows);
         Component summary = font.width(full) <= summaryAvail
               ? full
               : Component.translatable("creativeinv.config.summary.compact", cols, cols * rows);
         g.drawString(font, summary, (reset.x + reset.w + done.x - font.width(summary)) / 2,
               UiDraw.textY(reset.y, reset.h), p.textDim(), shadow);
      }

      boolean doneHover = done.hit(mouseX, mouseY);
      if (vanilla) {
         g.fill(done.x, done.y, done.x + done.w, done.y + done.h, doneHover ? p.accentHover() : p.accent());
         UiDraw.outline(g, done.x, done.y, done.w, done.h, p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, done.x, done.y, done.w, done.h, doneHover ? p.accentHover() : p.accent(), radius);
      }
      Component doneLabel = Component.translatable("creativeinv.config.close");
      var doneText = UiDraw.truncate(doneLabel, done.w - 8);
      g.drawString(font, doneText, done.x + (done.w - font.width(doneText)) / 2, UiDraw.textY(done.y, done.h),
            p.accentText(), shadow);
   }

   private void drawLabel(GuiGraphics g, Font font, Component label, int x, int row, int height, int color, boolean shadow) {
      g.drawString(font, label, x, UiDraw.textY(this.rowY(row, height), this.rowH(height)), color, shadow);
   }

   private static List<Component> panelLabels() {
      List<Component> out = new ArrayList<>();
      for (CreativeLayout.PanelPreset preset : CreativeConfig.panelPresets()) {
         out.add(Component.translatable("creativeinv.config.preset." + preset.id()));
      }
      return out;
   }

   private static List<Component> screenLabels() {
      List<Component> out = new ArrayList<>();
      for (String id : CreativeConfig.SCREENS) {
         out.add(Component.translatable("creativeinv.config.screen." + id));
      }
      return out;
   }

   private void drawSegments(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius, int row,
         List<Component> labels, int selected, int mouseX, int mouseY, int width, int height) {
      int count = labels.size();
      for (int i = 0; i < count; i++) {
         Rect r = this.segmentRect(row, i, count, width, height);
         boolean sel = i == selected;
         boolean hov = r.hit(mouseX, mouseY);
         int fill = sel ? p.surfaceActive() : hov ? p.surfaceHover() : p.surface();
         if (vanilla) {
            g.fill(r.x, r.y, r.x + r.w, r.y + r.h, fill);
            UiDraw.outline(g, r.x, r.y, r.w, r.h, sel ? p.borderStrong() : p.border(), 0);
         } else {
            UiDraw.pixelRound(g, r.x, r.y, r.w, r.h, fill, radius);
            UiDraw.outline(g, r.x, r.y, r.w, r.h, sel ? p.borderStrong() : p.border(), radius);
            if (sel) {
               UiDraw.rect(g, r.x + 2, r.y + r.h - 2, r.w - 4, 2, p.accent());
            }
         }
         var text = UiDraw.truncate(labels.get(i), r.w - 6);
         g.drawString(font, text, r.x + (r.w - font.width(text)) / 2, UiDraw.textY(r.y, r.h),
               sel ? p.text() : p.textMuted(), Theme.current().textShadow());
      }
   }

   private void drawThemeControl(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius,
         int width, int height, int mouseX, int mouseY) {
      Component label = Component.translatable("creativeinv.config.theme." + CreativeConfig.theme());
      this.drawStepper(g, font, p, vanilla, radius, width, height, mouseX, mouseY, ROW_THEME, label, true, true);
   }

   private void drawGridControl(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius,
         int width, int height, int mouseX, int mouseY) {
      Component label = Component.translatable("creativeinv.config.grid." + CreativeConfig.gridStyle());
      this.drawStepper(g, font, p, vanilla, radius, width, height, mouseX, mouseY, ROW_GRID, label, false, true);
   }

   private void drawTextureControl(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius,
         int width, int height, int mouseX, int mouseY) {
      Component label = Component.translatable("creativeinv.config.texture." + CreativeConfig.surfaceTexture());
      this.drawStepper(g, font, p, vanilla, radius, width, height, mouseX, mouseY, ROW_TEXTURE, label, false, true);
   }

   private void drawStepper(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius, int width, int height,
         int mouseX, int mouseY, int row, Component rawLabel, boolean withSwatch, boolean highlightCenter) {
      Stepper step = this.stepper(row, width, height, rawLabel, withSwatch);
      Rect plate = step.plate();
      Rect prev = step.prev();
      Rect next = step.next();
      boolean prevHover = prev.hit(mouseX, mouseY);
      boolean nextHover = next.hit(mouseX, mouseY);
      boolean centerHover = highlightCenter && step.control().hit(mouseX, mouseY) && !prevHover && !nextHover;
      if (vanilla) {
         g.fill(plate.x, plate.y, plate.x + plate.w, plate.y + plate.h,
               centerHover ? p.surfaceHover() : p.bg2());
         if (prevHover) {
            g.fill(prev.x, prev.y, prev.x + prev.w, prev.y + prev.h, p.surfaceHover());
         }
         if (nextHover) {
            g.fill(next.x, next.y, next.x + next.w, next.y + next.h, p.surfaceHover());
         }
         UiDraw.outline(g, plate.x, plate.y, plate.w, plate.h, p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, plate.x, plate.y, plate.w, plate.h,
               centerHover ? p.surfaceHover() : p.surface(), radius);
         if (prevHover) {
            UiDraw.pixelRound(g, prev.x, prev.y, prev.w, prev.h, p.surfaceHover(), radius);
         }
         if (nextHover) {
            UiDraw.pixelRound(g, next.x, next.y, next.w, next.h, p.surfaceHover(), radius);
         }
         UiDraw.outline(g, plate.x, plate.y, plate.w, plate.h, p.border(), radius);
      }

      Icons.draw(g, Icon.ARROW_LEFT, prev.x + (prev.w - 8) / 2, prev.y + (prev.h - 8) / 2, 8,
            prevHover ? p.text() : p.textMuted());
      Icons.draw(g, Icon.ARROW_RIGHT, next.x + (next.w - 8) / 2, next.y + (next.h - 8) / 2, 8,
            nextHover ? p.text() : p.textMuted());
      if (withSwatch) {
         Rect sw = step.swatch();
         g.fill(sw.x, sw.y, sw.x + sw.w, sw.y + sw.h, p.bg());
         UiDraw.outline(g, sw.x, sw.y, sw.w, sw.h, p.borderStrong(), vanilla ? 0 : 1);
         g.fill(sw.x + 2, sw.y + 2, sw.x + sw.w - 2, sw.y + sw.h - 2, p.accent());
      }
      Rect chev = step.chevron();
      Icons.draw(g, Icon.CHEVRON_DOWN, chev.x, chev.y, 8, centerHover ? p.text() : p.textMuted());
      g.drawString(font, step.label(), step.textX(), UiDraw.textY(plate.y, plate.h), p.text(),
            Theme.current().textShadow());
   }

   private void drawSlider(GuiGraphics g, Font font, Palette p, boolean vanilla, int radius, int row, int value, int min,
         int max, Component valueLabel, boolean dragging, int width, int height, int mouseX, int mouseY, int text,
         boolean shadow) {
      Rect track = this.sliderTrack(row, width, height);
      int rowY = this.rowY(row, height);
      g.drawString(font, UiDraw.truncate(valueLabel, this.valueW() - 4), this.controlX(width),
            UiDraw.textY(rowY, this.rowH(height)), text, shadow);
      if (vanilla) {
         g.fill(track.x, track.y, track.x + track.w, track.y + track.h, p.borderStrong());
      } else {
         UiDraw.pixelRound(g, track.x, track.y, track.w, track.h, p.surfaceActive(), 1);
      }
      int knobW = 6;
      double t = (value - min) / (double)Math.max(1, max - min);
      int knobX = track.x + (int)Math.round(t * Math.max(1, track.w - knobW));
      int fillTo = Math.min(track.x + track.w, knobX + knobW / 2);
      UiDraw.rect(g, track.x, track.y, Math.max(0, fillTo - track.x), track.h, p.accent());
      boolean knobHover = dragging
            || new Rect(track.x - 8, rowY, track.w + 16, this.rowH(height)).hit(mouseX, mouseY);
      int knobY = track.y - 4;
      if (vanilla) {
         g.fill(knobX, knobY, knobX + knobW, knobY + 12, knobHover ? p.bg() : p.surface());
         UiDraw.outline(g, knobX, knobY, knobW, 12, p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, knobX, knobY, knobW, 12, knobHover ? text : p.accentHover(), 2);
         UiDraw.outline(g, knobX, knobY, knobW, 12, p.borderStrong(), 2);
      }
   }

   private record Stepper(Rect control, Rect plate, Rect prev, Rect next, Rect swatch, Rect chevron,
         FormattedCharSequence label, int textX) {
   }

}
