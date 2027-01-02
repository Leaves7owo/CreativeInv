package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CreativeSettingsLayoutTest {
   @Test
   void fixedGeometryStaysNarrowAndTall() {
      assertEquals(228, CreativeSettingsLayout.panelW(1.0F));
      assertEquals(26, CreativeSettingsLayout.headH(1.0F));
      assertEquals(22, CreativeSettingsLayout.rowH(1.0F));
      assertEquals(30, CreativeSettingsLayout.footH(1.0F));
      assertEquals(284, CreativeSettingsLayout.panelH(360, 1.0F));
   }

   @Test
   void rowsShrinkToKeepThePanelOnSmallScreens() {
      assertEquals(22, CreativeSettingsLayout.rowH(320, 1.0F));
      assertEquals(16, CreativeSettingsLayout.rowH(240, 1.0F));
      assertEquals(14, CreativeSettingsLayout.rowH(180, 1.0F));
      for (int height : new int[] {180, 200, 240, 270, 320}) {
         int panelH = CreativeSettingsLayout.panelH(height, 1.0F);
         assertTrue(panelH <= height - 8 || CreativeSettingsLayout.rowH(height, 1.0F) == CreativeSettingsLayout.MIN_ROW_H,
               "panel of height " + panelH + " should fit in " + height);
      }
   }

   @Test
   void panelAndFooterAnchorInsideScreen() {
      float scale = 1.0F;
      assertEquals(46, CreativeSettingsLayout.panelX(320, scale));
      assertEquals(8, CreativeSettingsLayout.panelY(260, scale));
      assertEquals(8, CreativeSettingsLayout.panelY(180, scale));
      assertEquals(222, CreativeSettingsLayout.footerY(260, scale));
      assertEquals(8, CreativeSettingsLayout.footerPadH(scale));

      Rect reset = CreativeSettingsLayout.footerButton(320, 260, scale, 50, false);
      assertEquals(new Rect(54, 228, 50, 18), reset);
      Rect done = CreativeSettingsLayout.footerButton(320, 260, scale, 50, true);
      assertEquals(new Rect(216, 228, 50, 18), done);
      Rect close = CreativeSettingsLayout.closeRect(320, 260, scale);
      assertEquals(new Rect(254, 15, 12, 12), close);
   }

   @Test
   void segmentsAndSliderStayWithinControlColumn() {
      float scale = 1.0F;
      assertEquals(134, CreativeSettingsLayout.controlX(320, scale));
      assertEquals(132, CreativeSettingsLayout.controlW(scale));
      assertEquals(36, CreativeSettingsLayout.rowY(0, 260, scale));
      assertEquals(108, CreativeSettingsLayout.rowY(4, 260, scale));

      Rect first = CreativeSettingsLayout.segmentRect(0, 0, 3, 320, 260, scale);
      Rect second = CreativeSettingsLayout.segmentRect(0, 1, 3, 320, 260, scale);
      Rect third = CreativeSettingsLayout.segmentRect(0, 2, 3, 320, 260, scale);
      assertEquals(new Rect(134, 37, 42, 16), first);
      assertEquals(new Rect(179, 37, 42, 16), second);
      assertEquals(new Rect(224, 37, 42, 16), third);

      Rect track = CreativeSettingsLayout.sliderTrack(4, 320, 260, scale);
      assertEquals(new Rect(190, 115, 76, 4), track);
      assertEquals(12, CreativeSettingsLayout.sliderValue(0, 4, 12, 28, 320, 260, scale));
      assertEquals(12, CreativeSettingsLayout.sliderValue(183, 4, 12, 28, 320, 260, scale));
      assertEquals(20, CreativeSettingsLayout.sliderValue(230, 4, 12, 28, 320, 260, scale));
      assertEquals(28, CreativeSettingsLayout.sliderValue(999, 4, 12, 28, 320, 260, scale));
   }

   @Test
   void explicitSizeSlidersMapZeroToAutoAndCoverTheAllowedRange() {
      assertEquals(0, CreativeSettingsLayout.colsToSlider(0));
      assertEquals(1, CreativeSettingsLayout.colsToSlider(CreativeLayout.MIN_COLS));
      assertEquals(CreativeSettingsLayout.COLS_SLIDER_MAX, CreativeSettingsLayout.colsToSlider(CreativeLayout.MAX_COLS));
      assertEquals(0, CreativeSettingsLayout.sliderToCols(0));
      assertEquals(CreativeLayout.MIN_COLS, CreativeSettingsLayout.sliderToCols(1));
      assertEquals(CreativeLayout.MAX_COLS, CreativeSettingsLayout.sliderToCols(CreativeSettingsLayout.COLS_SLIDER_MAX));
      for (int cols = CreativeLayout.MIN_COLS; cols <= CreativeLayout.MAX_COLS; cols++) {
         assertEquals(cols, CreativeSettingsLayout.sliderToCols(CreativeSettingsLayout.colsToSlider(cols)));
      }

      assertEquals(0, CreativeSettingsLayout.rowsToSlider(0));
      assertEquals(1, CreativeSettingsLayout.rowsToSlider(CreativeLayout.MIN_ROWS));
      assertEquals(CreativeSettingsLayout.ROWS_SLIDER_MAX, CreativeSettingsLayout.rowsToSlider(CreativeLayout.MAX_ROWS));
      assertEquals(0, CreativeSettingsLayout.sliderToRows(0));
      assertEquals(CreativeLayout.MIN_ROWS, CreativeSettingsLayout.sliderToRows(1));
      assertEquals(CreativeLayout.MAX_ROWS, CreativeSettingsLayout.sliderToRows(CreativeSettingsLayout.ROWS_SLIDER_MAX));
      for (int rows = CreativeLayout.MIN_ROWS; rows <= CreativeLayout.MAX_ROWS; rows++) {
         assertEquals(rows, CreativeSettingsLayout.sliderToRows(CreativeSettingsLayout.rowsToSlider(rows)));
      }
   }
}
