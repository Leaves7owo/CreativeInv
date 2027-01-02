package dev.timeyea.creativeinv.menu.client.creative;

/**
 * Pure geometry for the settings panel. Kept free of Minecraft classes so the
 * dialog layout can be unit tested without a client instance.
 */
final class CreativeSettingsLayout {
   static final int HEAD_H = 26;
   static final int BASE_ROW_H = 22;
   static final int BASE_FOOT_H = 30;
   static final int BASE_PAD = 8;
   static final int ROWS = 10;
   static final int MIN_ROW_H = 14;
   static final int BASE_LABEL_W = 80;
   static final int BASE_SEG_H = 16;
   static final int BASE_VALUE_W = 56;
   static final int ROW_THEME = 0;
   static final int ROW_GRID = 1;
   static final int ROW_TEXTURE = 2;
   static final int ROW_PANEL = 3;
   static final int ROW_PANEL_COLS = 4;
   static final int ROW_PANEL_ROWS = 5;
   static final int ROW_CELL = 6;
   static final int ROW_SIDEBAR = 7;
   static final int ROW_SIDEBAR_WIDTH = 8;
   static final int ROW_SCREEN = 9;
   /** Slider positions of the explicit-size sliders: 0 = automatic, then every allowed value. */
   static final int COLS_SLIDER_MAX = CreativeLayout.MAX_COLS - CreativeLayout.MIN_COLS + 1;
   static final int ROWS_SLIDER_MAX = CreativeLayout.MAX_ROWS - CreativeLayout.MIN_ROWS + 1;
   private static final int BASE_W = 228;

   private CreativeSettingsLayout() {
   }

   static int panelW(float scale) {
      return Math.round(BASE_W * scale);
   }

   static int headH(float scale) {
      return Math.max(22, Math.round(HEAD_H * scale));
   }

   static int rowH(float scale) {
      return Math.max(20, Math.round(BASE_ROW_H * scale));
   }

   /** Row height that shrinks so all {@link #ROWS} rows fit inside {@code height}. */
   static int rowH(int height, float scale) {
      int base = rowH(scale);
      int available = height - 16 - headH(scale) - 8 - footH(scale);
      int fit = available / ROWS;
      return Math.max(MIN_ROW_H, Math.min(base, fit));
   }

   static int footH(float scale) {
      return Math.max(26, Math.round(BASE_FOOT_H * scale));
   }

   static int pad(float scale) {
      return Math.round(BASE_PAD * scale);
   }

   static int labelW(float scale) {
      return Math.round(BASE_LABEL_W * scale);
   }

   static int segH(float scale) {
      return Math.max(14, Math.round(BASE_SEG_H * scale));
   }

   static int valueW(float scale) {
      return Math.round(BASE_VALUE_W * scale);
   }

   static int panelH(int height, float scale) {
      return headH(scale) + ROWS * rowH(height, scale) + 8 + footH(scale);
   }

   static int panelX(int width, float scale) {
      return (width - panelW(scale)) / 2;
   }

   static int panelY(int height, float scale) {
      return Math.max(8, (height - panelH(height, scale)) / 2);
   }

   static int rowY(int row, int height, float scale) {
      return panelY(height, scale) + headH(scale) + 2 + row * rowH(height, scale);
   }

   static int controlX(int width, float scale) {
      return panelX(width, scale) + pad(scale) + labelW(scale);
   }

   static int controlW(float scale) {
      return panelW(scale) - pad(scale) - labelW(scale) - pad(scale);
   }

   static int footerY(int height, float scale) {
      return panelY(height, scale) + headH(scale) + ROWS * rowH(height, scale) + 8;
   }

   static Rect segmentRect(int row, int index, int count, int width, int height, float scale) {
      int gap = 3;
      int w = (controlW(scale) - gap * (count - 1)) / count;
      int x = controlX(width, scale) + index * (w + gap);
      int rowH = rowH(height, scale);
      int h = Math.min(segH(scale), Math.max(10, rowH - 2));
      int y = rowY(row, height, scale) + (rowH - h) / 2;
      return new Rect(x, y, w, h);
   }

   static Rect closeRect(int width, int height, float scale) {
      return new Rect(panelX(width, scale) + panelW(scale) - pad(scale) - 12,
            panelY(height, scale) + (headH(scale) - 12) / 2, 12, 12);
   }

   /** Footer button anchored at the panel's left or right edge. */
   static Rect footerButton(int width, int height, float scale, int buttonWidth, boolean alignRight) {
      int x = alignRight
            ? panelX(width, scale) + panelW(scale) - pad(scale) - buttonWidth
            : panelX(width, scale) + pad(scale);
      return new Rect(x, footerY(height, scale) + (footH(scale) - 18) / 2, buttonWidth, 18);
   }

   static int footerPadH(float scale) {
      return Math.max(6, Math.round(8 * scale));
   }

   static Rect sliderTrack(int row, int width, int height, float scale) {
      int x = controlX(width, scale) + valueW(scale);
      int w = controlW(scale) - valueW(scale);
      int y = rowY(row, height, scale) + rowH(height, scale) / 2 - 2;
      return new Rect(x, y, w, 4);
   }

   static int sliderValue(double mouseX, int row, int min, int max, int width, int height, float scale) {
      Rect track = sliderTrack(row, width, height, scale);
      int knobW = 6;
      double t = (mouseX - track.x - knobW / 2.0) / Math.max(1, track.w - knobW);
      t = Math.max(0.0, Math.min(1.0, t));
      return min + (int)Math.round(t * (max - min));
   }

   static int colsToSlider(int cols) {
      return cols <= 0 ? 0 : cols - CreativeLayout.MIN_COLS + 1;
   }

   static int sliderToCols(int position) {
      return position <= 0 ? CreativeLayout.PANEL_COLS_AUTO : position - 1 + CreativeLayout.MIN_COLS;
   }

   static int rowsToSlider(int rows) {
      return rows <= 0 ? 0 : rows - CreativeLayout.MIN_ROWS + 1;
   }

   static int sliderToRows(int position) {
      return position <= 0 ? CreativeLayout.PANEL_ROWS_AUTO : position - 1 + CreativeLayout.MIN_ROWS;
   }
}
