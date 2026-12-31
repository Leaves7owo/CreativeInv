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
   static final int ROWS = 8;
   static final int BASE_LABEL_W = 80;
   static final int BASE_SEG_H = 16;
   static final int BASE_VALUE_W = 60;
   static final int ROW_THEME = 0;
   static final int ROW_GRID = 1;
   static final int ROW_TEXTURE = 2;
   static final int ROW_PANEL = 3;
   static final int ROW_CELL = 4;
   static final int ROW_SIDEBAR = 5;
   static final int ROW_SIDEBAR_WIDTH = 6;
   static final int ROW_SCREEN = 7;
   private static final int BASE_W = 256;

   private CreativeSettingsLayout() {
   }

   static float scale(String panelSize) {
      if (CreativeLayout.PANEL_MEDIUM.equals(panelSize)) {
         return 0.94F;
      }
      return CreativeLayout.PANEL_SMALL.equals(panelSize) ? 0.88F : 1.0F;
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

   static int panelH(float scale) {
      return headH(scale) + ROWS * rowH(scale) + 8 + footH(scale);
   }

   static int panelX(int width, float scale) {
      return (width - panelW(scale)) / 2;
   }

   static int panelY(int height, float scale) {
      return Math.max(8, (height - panelH(scale)) / 2);
   }

   static int rowY(int row, int height, float scale) {
      return panelY(height, scale) + headH(scale) + 2 + row * rowH(scale);
   }

   static int controlX(int width, float scale) {
      return panelX(width, scale) + pad(scale) + labelW(scale);
   }

   static int controlW(float scale) {
      return panelW(scale) - pad(scale) - labelW(scale) - pad(scale);
   }

   static int footerY(int height, float scale) {
      return panelY(height, scale) + headH(scale) + ROWS * rowH(scale) + 8;
   }

   static Rect segmentRect(int row, int index, int count, int width, int height, float scale) {
      int gap = 3;
      int w = (controlW(scale) - gap * (count - 1)) / count;
      int x = controlX(width, scale) + index * (w + gap);
      int y = rowY(row, height, scale) + (rowH(scale) - segH(scale)) / 2;
      return new Rect(x, y, w, segH(scale));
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
      int y = rowY(row, height, scale) + rowH(scale) / 2 - 2;
      return new Rect(x, y, w, 4);
   }

   static int sliderValue(double mouseX, int row, int min, int max, int width, int height, float scale) {
      Rect track = sliderTrack(row, width, height, scale);
      int knobW = 6;
      double t = (mouseX - track.x - knobW / 2.0) / Math.max(1, track.w - knobW);
      t = Math.max(0.0, Math.min(1.0, t));
      return min + (int)Math.round(t * (max - min));
   }
}
