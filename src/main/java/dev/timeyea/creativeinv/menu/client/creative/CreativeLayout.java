package dev.timeyea.creativeinv.menu.client.creative;

import java.util.List;

/**
 * Pure geometry for the creative screen. Kept free of Minecraft classes so the
 * layout can be unit tested. All coordinates are relative to the screen origin
 * ({@code leftPos}, {@code topPos}).
 */
public final class CreativeLayout {
   public static final int BASE_CELL = 18;
   public static final int CELL_MIN = 12;
   public static final int CELL_MAX = 28;
   public static final int CELL_DEFAULT = 18;
   public static final int SIDE_X = 6;
   public static final int SIDE_MIN = 96;
   public static final int SIDE_MAX = 120;
   public static final int SIDE_COLLAPSED = 24;
   /** Stored value meaning "derive the sidebar width from the window size". */
   public static final int SIDE_WIDTH_AUTO = 0;
   /** Explicit sidebar widths live in this range, whatever the window size. */
   public static final int SIDE_WIDTH_MIN = 96;
   public static final int SIDE_WIDTH_MAX = 200;
   public static final int FOOT_H = 20;
   public static final String PANEL_AUTO = "auto";
   public static final String PANEL_MEDIUM = "medium";
   public static final String PANEL_SMALL = "small";
   public static final int MEDIUM_WIDTH = 480;
   public static final int MEDIUM_ROWS = 10;
   public static final int SMALL_WIDTH = 360;
   public static final int SMALL_ROWS = 8;
   public static final int MAX_COLS = 24;
   public static final int MAX_ROWS = 12;
   public static final int MIN_COLS = 9;
   public static final int MIN_ROWS = 4;
   /** Stored value meaning "derive the column count from the window size and panel preset". */
   public static final int PANEL_COLS_AUTO = 0;
   /** Stored value meaning "derive the row count from the window size and panel preset". */
   public static final int PANEL_ROWS_AUTO = 0;
   /** Quick grid presets offered by the settings panel: automatic, then fixed column/row pairs. */
   public record PanelPreset(String id, int cols, int rows) {
   }

   public static final List<PanelPreset> PANEL_PRESETS = List.of(
         new PanelPreset("auto", PANEL_COLS_AUTO, PANEL_ROWS_AUTO),
         new PanelPreset("compact", 12, 8),
         new PanelPreset("normal", 16, 9),
         new PanelPreset("wide", 20, 11));

   public final int width;
   public final int height;
   public final int cell;
   public final boolean collapsed;
   public final String panelSize;
   public final int sideW;
   public final int cols;
   public final int rows;
   public final int gridX;
   public final int gridW;
   public final int gridBottom;
   public final int barX;
   public final int fieldX;
   public final int fieldW;
   public final int hotbarX;
   public final int hotbarY;
   public final int midX;
   public final int recentX;
   public final int recentN;
   public final int mainY;
   public final int figX;
   public final int figY;
   public final int figW;
   public final int figH;
   public final int offX;
   public final int offY;
   public final int binX;
   public final int binY;
   public final int[] armX;
   public final int[] armY;
   public final int imageWidth;
   public final int imageHeight;

   /**
    * User preferences that drive the geometry. Pure data, no Minecraft or config dependency.
    * {@code panelCols} / {@code panelRows} are explicit grid sizes; {@code 0} means automatic.
    */
   public record Settings(int cellSize, int sidebarWidth, boolean sidebarCollapsed, String panelSize,
         int panelCols, int panelRows) {
      public Settings {
         sidebarWidth = normalizeSidebarWidth(sidebarWidth);
         panelSize = normalizePanelSize(panelSize);
         panelCols = normalizePanelCols(panelCols);
         panelRows = normalizePanelRows(panelRows);
      }

      public Settings(int cellSize, int sidebarWidth, boolean sidebarCollapsed, String panelSize) {
         this(cellSize, sidebarWidth, sidebarCollapsed, panelSize, PANEL_COLS_AUTO, PANEL_ROWS_AUTO);
      }
   }

   private CreativeLayout(int width, int height, Settings settings) {
      this.width = width;
      this.height = height;
      this.collapsed = settings.sidebarCollapsed();
      this.panelSize = settings.panelSize();
      int roomW = width * 7 / 10;
      int roomH = height * 7 / 10;
      int maxRows = MAX_ROWS;
      if (PANEL_MEDIUM.equals(this.panelSize)) {
         roomW = Math.min(roomW, Math.max(MEDIUM_WIDTH, SIDE_MIN + 31 + CELL_MIN * MIN_COLS));
         maxRows = MEDIUM_ROWS;
      } else if (PANEL_SMALL.equals(this.panelSize)) {
         roomW = Math.min(roomW, Math.max(SMALL_WIDTH, SIDE_MIN + 31 + CELL_MIN * MIN_COLS));
         maxRows = SMALL_ROWS;
      }
      int cell = clamp(settings.cellSize(), CELL_MIN, CELL_MAX);
      int requestedCols = settings.panelCols();
      int requestedRows = settings.panelRows();
      int sideW;
      if (this.collapsed) {
         sideW = SIDE_COLLAPSED;
      } else if (requestedCols > 0) {
         sideW = resolveSidebarWidthForCols(width, roomW, cell, settings.sidebarWidth(), requestedCols);
      } else {
         sideW = resolveSidebarWidth(width, roomW, cell, settings.sidebarWidth());
      }
      this.sideW = sideW;
      int gridXBase = SIDE_X + sideW + 11;
      int maxGridW = width - gridXBase - 14;
      if (maxGridW >= CELL_MIN * MIN_COLS && cell > maxGridW / MIN_COLS) {
         cell = Math.max(CELL_MIN, maxGridW / MIN_COLS);
      }

      // The inventory page draws its nine columns at the fixed vanilla size (162 px),
      // so the grid never shrinks narrower than that.
      int colsMin = Math.max(MIN_COLS, (162 + cell - 1) / cell);
      int cols;
      if (requestedCols > 0) {
         // An explicit column count overrides the window-derived width and panel preset, but the
         // grid still has to fit on screen; the sidebar already gave way above.
         int capacity = Math.max(colsMin, maxGridW / cell);
         cols = clamp(Math.min(requestedCols, capacity), colsMin, MAX_COLS);
      } else {
         cols = clamp((roomW - sideW - 31) / cell, colsMin, MAX_COLS);
         if (maxGridW >= colsMin * cell) {
            cols = Math.min(cols, maxGridW / cell);
         }
      }

      this.cell = cell;
      this.cols = cols;
      if (requestedRows > 0) {
         int capacity = Math.max(MIN_ROWS, (height - 69) / cell);
         this.rows = clamp(Math.min(requestedRows, Math.min(MAX_ROWS, capacity)), MIN_ROWS, MAX_ROWS);
      } else {
         this.rows = clamp((roomH - 69) / cell, MIN_ROWS, maxRows);
      }
      this.gridX = gridXBase;
      this.gridW = this.cols * cell;
      this.gridBottom = 29 + this.rows * cell;
      this.barX = this.gridX + this.gridW + 2;
      this.hotbarY = this.gridBottom + 15;
      this.midX = this.gridX + Math.max(0, (this.gridW - 162) / 2);
      int recent = (this.gridW - 180) / BASE_CELL;
      this.recentN = recent >= 4 ? recent : 0;
      this.recentX = this.gridX + 180;
      this.hotbarX = this.recentN > 0 ? this.gridX : this.midX;
      this.fieldW = clamp(this.gridW * 2 / 5, 72, 150);
      this.fieldX = this.barX + 4 - this.fieldW;
      this.imageWidth = this.barX + 4 + 8;
      this.imageHeight = this.hotbarY + BASE_CELL + 7;
      int room = this.hotbarY - 15 - 29 - 6 - 54;
      this.figH = room < 36 ? 0 : Math.min(room, 96);
      int bandH = this.figH == 0 ? BASE_CELL : this.figH;
      int bandY = 29 + (room - bandH) / 2;
      int bandBottom = bandY + bandH;
      this.mainY = bandBottom + 6;
      this.binX = this.midX + 144;
      this.binY = this.offY = bandBottom - BASE_CELL;
      this.armX = new int[4];
      this.armY = new int[4];
      if (this.figH == 0) {
         for (int i = 0; i < 4; i++) {
            this.armX[i] = this.midX + i * BASE_CELL;
            this.armY[i] = bandY;
         }

         this.figX = this.midX;
         this.figY = bandY;
         this.figW = 0;
         this.offX = this.midX + 72 + 9;
      } else if (this.figH >= 72) {
         this.figW = clamp(this.figH * 3 / 4, 30, 96);
         this.figX = this.midX + BASE_CELL + 4;
         this.figY = bandY;

         for (int i = 0; i < 4; i++) {
            this.armX[i] = this.midX;
            this.armY[i] = bandY + (bandH - 72) / 2 + i * BASE_CELL;
         }

         this.offX = this.figX + this.figW + 4;
      } else {
         this.figW = clamp(this.figH * 3 / 4, 30, 64);
         this.figX = this.midX + BASE_CELL + 4;
         this.figY = bandY;
         int pairY = bandY + (bandH - 36) / 2;
         int rightX = this.figX + this.figW + 4;
         this.armX[0] = this.armX[1] = this.midX;
         this.armX[2] = this.armX[3] = rightX;
         this.armY[0] = this.armY[2] = pairY;
         this.armY[1] = this.armY[3] = pairY + BASE_CELL;
         this.offX = rightX + BASE_CELL + 8;
      }
   }

   /**
    * Resolves the sidebar width. An explicit user width is honoured as long as the panel still
    * fits on screen next to the minimum nine-column grid; otherwise the sidebar gives way first,
    * so item cells keep their chosen size.
    */
   private static int resolveSidebarWidth(int width, int roomW, int cell, int requested) {
      int sideW = requested > 0 ? requested : clamp(roomW / 4, SIDE_MIN, SIDE_MAX);
      int colsMin = Math.max(MIN_COLS, (162 + cell - 1) / cell);
      int widthBudget = width - SIDE_X - 11 - 14;
      int fit = widthBudget - colsMin * cell;
      if (sideW > fit) {
         sideW = Math.max(SIDE_MIN, fit);
      }
      return sideW;
   }

   /**
    * Sidebar resolution used when the user picked an explicit column count: the sidebar yields to
    * {@link #SIDE_MIN} first so the requested columns keep their cell size.
    */
   private static int resolveSidebarWidthForCols(int width, int roomW, int cell, int requested, int requestedCols) {
      int sideW = requested > 0 ? requested : clamp(roomW / 4, SIDE_MIN, SIDE_MAX);
      int colsMin = Math.max(MIN_COLS, (162 + cell - 1) / cell);
      int effectiveCols = clamp(Math.max(requestedCols, colsMin), MIN_COLS, MAX_COLS);
      int fit = width - SIDE_X - 11 - 14 - effectiveCols * cell;
      if (sideW > fit) {
         sideW = Math.max(SIDE_MIN, fit);
      }
      return sideW;
   }

   public static CreativeLayout compute(int width, int height, Settings settings) {
      return new CreativeLayout(width, height, settings);
   }

   public static CreativeLayout compute(int width, int height, int requestedCell, boolean collapsed) {
      return new CreativeLayout(width, height, new Settings(requestedCell, SIDE_WIDTH_AUTO, collapsed, PANEL_AUTO));
   }

   public static CreativeLayout compute(int width, int height, int requestedCell, boolean collapsed, String panelSize) {
      return new CreativeLayout(width, height, new Settings(requestedCell, SIDE_WIDTH_AUTO, collapsed, panelSize));
   }

   public static CreativeLayout compute(int width, int height, int requestedCell, int requestedSidebarWidth,
         boolean collapsed, String panelSize) {
      return new CreativeLayout(width, height, new Settings(requestedCell, requestedSidebarWidth, collapsed, panelSize));
   }

   /** 0 keeps the automatic width; any other value is clamped into the explicit width range. */
   public static int normalizeSidebarWidth(int value) {
      return value <= 0 ? SIDE_WIDTH_AUTO : clampExplicitSidebarWidth(value);
   }

   public static int clampExplicitSidebarWidth(int value) {
      return clamp(value, SIDE_WIDTH_MIN, SIDE_WIDTH_MAX);
   }

   /** 0 keeps the automatic column count; any other value is clamped into the explicit range. */
   public static int normalizePanelCols(int value) {
      return value <= 0 ? PANEL_COLS_AUTO : clamp(value, MIN_COLS, MAX_COLS);
   }

   /** 0 keeps the automatic row count; any other value is clamped into the explicit range. */
   public static int normalizePanelRows(int value) {
      return value <= 0 ? PANEL_ROWS_AUTO : clamp(value, MIN_ROWS, MAX_ROWS);
   }

   public static String normalizePanelSize(String id) {
      if (PANEL_MEDIUM.equalsIgnoreCase(id)) {
         return PANEL_MEDIUM;
      }
      if (PANEL_SMALL.equalsIgnoreCase(id)) {
         return PANEL_SMALL;
      }
      return PANEL_AUTO;
   }

   /** Index of the quick preset matching the explicit size, or -1 for a custom size. */
   public static int presetIndex(int cols, int rows) {
      for (int i = 0; i < PANEL_PRESETS.size(); i++) {
         PanelPreset preset = PANEL_PRESETS.get(i);
         if (preset.cols() == cols && preset.rows() == rows) {
            return i;
         }
      }
      return -1;
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }
}
