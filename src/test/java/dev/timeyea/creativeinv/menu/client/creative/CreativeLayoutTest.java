package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CreativeLayoutTest {
   @Test
   void default640x360UsesBaseCell() {
      CreativeLayout l = CreativeLayout.compute(640, 360, 18, false);
      assertEquals(18, l.cell);
      assertEquals(112, l.sideW);
      assertEquals(16, l.cols);
      assertEquals(10, l.rows);
      assertEquals(129, l.gridX);
      assertEquals(288, l.gridW);
      assertEquals(209, l.gridBottom);
      assertEquals(419, l.barX);
      assertEquals(224, l.hotbarY);
      assertEquals(192, l.midX);
      assertEquals(6, l.recentN);
      assertEquals(309, l.recentX);
      assertEquals(129, l.hotbarX);
      assertEquals(115, l.fieldW);
      assertEquals(308, l.fieldX);
      assertEquals(431, l.imageWidth);
      assertEquals(249, l.imageHeight);
      assertEquals(96, l.figH);
      assertEquals(214, l.figX);
      assertEquals(41, l.figY);
      assertEquals(72, l.figW);
      assertEquals(290, l.offX);
      assertEquals(336, l.binX);
      assertEquals(119, l.binY);
      assertEquals(119, l.offY);
      assertEquals(143, l.mainY);
      for (int i = 0; i < 4; i++) {
         assertEquals(192, l.armX[i]);
         assertEquals(53 + i * 18, l.armY[i]);
      }
   }

   @Test
   void collapsedSidebarUsesCompactRail() {
      CreativeLayout l = CreativeLayout.compute(640, 360, 18, true);
      assertTrue(l.collapsed);
      assertEquals(CreativeLayout.SIDE_COLLAPSED, l.sideW);
      assertEquals(41, l.gridX);
      assertEquals(21, l.cols);
      assertEquals(378, l.gridW);
      assertEquals(41, l.hotbarX);
      assertEquals(11, l.recentN);
   }

   @Test
   void requestedCellIsClampedAndFitsScreen() {
      assertEquals(CreativeLayout.CELL_MIN, CreativeLayout.compute(640, 360, 1, false).cell);
      assertEquals(28, CreativeLayout.compute(640, 360, 99, false).cell);

      CreativeLayout small = CreativeLayout.compute(320, 240, 28, false);
      assertEquals(21, small.cell);
      assertEquals(9, small.cols);
      assertTrue(small.gridW >= 162);
      assertTrue(small.imageWidth <= 320);
      assertTrue(small.imageHeight <= 240);
   }

   @Test
   void minimumCellKeepsInventoryWidth() {
      CreativeLayout l = CreativeLayout.compute(640, 360, 12, false);
      assertEquals(12, l.cell);
      assertTrue(l.gridW >= 162);
      assertEquals(24, l.cols);
      assertEquals(12, l.rows);
   }

   @Test
   void collapsedMinimumWidthStillFits() {
      CreativeLayout l = CreativeLayout.compute(320, 240, 12, true);
      assertTrue(l.imageWidth <= 320);
      assertTrue(l.imageHeight <= 240);
   }

   @Test
   void mediumPanelCapsWidthAndRows() {
      CreativeLayout l = CreativeLayout.compute(1920, 1060, 18, false, CreativeLayout.PANEL_MEDIUM);
      assertEquals(CreativeLayout.PANEL_MEDIUM, l.panelSize);
      assertEquals(120, l.sideW);
      assertEquals(137, l.gridX);
      assertEquals(18, l.cols);
      assertEquals(10, l.rows);
      assertEquals(324, l.gridW);
      assertEquals(209, l.gridBottom);
      assertEquals(224, l.hotbarY);
      assertEquals(475, l.imageWidth);
      assertEquals(249, l.imageHeight);
      assertEquals(218, l.midX);
      assertEquals(8, l.recentN);
      assertTrue(l.imageWidth <= CreativeLayout.MEDIUM_WIDTH + 20);
   }

   @Test
   void smallPanelUsesNarrowPreset() {
      CreativeLayout l = CreativeLayout.compute(1920, 1060, 18, false, CreativeLayout.PANEL_SMALL);
      assertEquals(CreativeLayout.PANEL_SMALL, l.panelSize);
      assertEquals(96, l.sideW);
      assertEquals(113, l.gridX);
      assertEquals(12, l.cols);
      assertEquals(8, l.rows);
      assertEquals(216, l.gridW);
      assertEquals(173, l.gridBottom);
      assertEquals(188, l.hotbarY);
      assertEquals(343, l.imageWidth);
      assertEquals(213, l.imageHeight);
      assertEquals(140, l.midX);
      assertEquals(0, l.recentN);
      assertEquals(293, l.recentX);
      assertEquals(140, l.hotbarX);
   }

   @Test
   void smallPanelOnSmallWindowMatchesPreset() {
      CreativeLayout l = CreativeLayout.compute(640, 360, 18, false, CreativeLayout.PANEL_SMALL);
      assertEquals(96, l.sideW);
      assertEquals(113, l.gridX);
      assertEquals(12, l.cols);
      assertEquals(8, l.rows);
      assertEquals(216, l.gridW);
      assertEquals(343, l.imageWidth);
      assertEquals(213, l.imageHeight);
      assertEquals(188, l.hotbarY);
   }

   @Test
   void mediumPanelOnSmallWindowFallsBackToAutoSize() {
      CreativeLayout auto = CreativeLayout.compute(640, 360, 18, false);
      CreativeLayout medium = CreativeLayout.compute(640, 360, 18, false, CreativeLayout.PANEL_MEDIUM);
      assertEquals(auto.cols, medium.cols);
      assertEquals(auto.rows, medium.rows);
      assertEquals(auto.sideW, medium.sideW);
      assertEquals(auto.imageWidth, medium.imageWidth);
   }

   @Test
   void invalidPanelSizeNormalizesToAuto() {
      assertEquals(CreativeLayout.PANEL_AUTO, CreativeLayout.normalizePanelSize("huge"));
      assertEquals(CreativeLayout.PANEL_AUTO, CreativeLayout.normalizePanelSize(null));
      assertEquals(CreativeLayout.PANEL_MEDIUM, CreativeLayout.normalizePanelSize("MEDIUM"));
      assertEquals(CreativeLayout.PANEL_SMALL, CreativeLayout.normalizePanelSize("Small"));
      assertEquals(CreativeLayout.PANEL_AUTO, CreativeLayout.compute(640, 360, 18, false, "nope").panelSize);
   }

   @Test
   void explicitSidebarWidthWidensListAndShiftsGrid() {
      CreativeLayout l = CreativeLayout.compute(640, 360, 18, 160, false, CreativeLayout.PANEL_AUTO);
      assertEquals(160, l.sideW);
      assertEquals(177, l.gridX);
      assertEquals(14, l.cols);
      assertEquals(252, l.gridW);
      assertEquals(222, l.midX);
      assertEquals(4, l.recentN);
      assertEquals(443, l.imageWidth);
      assertEquals(249, l.imageHeight);
      assertTrue(l.imageWidth <= 640);
   }

   @Test
   void explicitSidebarWidthOnLargeWindowKeepsFullColumnCount() {
      CreativeLayout l = CreativeLayout.compute(1280, 720, 18, 160, false, CreativeLayout.PANEL_AUTO);
      assertEquals(160, l.sideW);
      assertEquals(24, l.cols);
      assertEquals(432, l.gridW);
      assertEquals(12, l.rows);
      assertEquals(623, l.imageWidth);

      CreativeLayout wide = CreativeLayout.compute(1920, 1060, 18, 200, false, CreativeLayout.PANEL_AUTO);
      assertEquals(200, wide.sideW);
      assertEquals(217, wide.gridX);
      assertEquals(24, wide.cols);
      assertEquals(432, wide.gridW);
      assertEquals(663, wide.imageWidth);
   }

   @Test
   void explicitSidebarWidthYieldsOnSmallWindow() {
      CreativeLayout l = CreativeLayout.compute(320, 240, 18, 200, false, CreativeLayout.PANEL_AUTO);
      assertEquals(127, l.sideW);
      assertEquals(144, l.gridX);
      assertEquals(9, l.cols);
      assertEquals(162, l.gridW);
      assertTrue(l.imageWidth <= 320);
      assertTrue(l.imageHeight <= 240);
   }

   @Test
   void sidebarWidthNormalizesAutoAndClampsExplicitValues() {
      assertEquals(CreativeLayout.SIDE_WIDTH_AUTO, CreativeLayout.normalizeSidebarWidth(0));
      assertEquals(CreativeLayout.SIDE_WIDTH_AUTO, CreativeLayout.normalizeSidebarWidth(-40));
      assertEquals(CreativeLayout.SIDE_WIDTH_MIN, CreativeLayout.normalizeSidebarWidth(1));
      assertEquals(CreativeLayout.SIDE_WIDTH_MIN, CreativeLayout.normalizeSidebarWidth(50));
      assertEquals(96, CreativeLayout.normalizeSidebarWidth(96));
      assertEquals(200, CreativeLayout.normalizeSidebarWidth(500));
      assertEquals(200, CreativeLayout.clampExplicitSidebarWidth(500));
      assertEquals(96, CreativeLayout.clampExplicitSidebarWidth(10));
   }

   @Test
   void collapsedSidebarIgnoresExplicitWidth() {
      CreativeLayout collapsed = CreativeLayout.compute(640, 360, 18, true);
      CreativeLayout explicit = CreativeLayout.compute(640, 360, 18, 200, true, CreativeLayout.PANEL_AUTO);
      assertEquals(collapsed.sideW, explicit.sideW);
      assertEquals(CreativeLayout.SIDE_COLLAPSED, explicit.sideW);
      assertEquals(collapsed.gridX, explicit.gridX);
      assertEquals(collapsed.cols, explicit.cols);
      assertEquals(collapsed.imageWidth, explicit.imageWidth);
   }

   @Test
   void layoutSettingsNormalizeValues() {
      CreativeLayout.Settings s = new CreativeLayout.Settings(99, 500, false, "nope");
      assertEquals(CreativeLayout.SIDE_WIDTH_MAX, s.sidebarWidth());
      assertEquals(CreativeLayout.PANEL_AUTO, s.panelSize());
      CreativeLayout l = CreativeLayout.compute(1920, 1060, new CreativeLayout.Settings(18, 500, false,
            CreativeLayout.PANEL_AUTO));
      assertEquals(200, l.sideW);
   }
}
