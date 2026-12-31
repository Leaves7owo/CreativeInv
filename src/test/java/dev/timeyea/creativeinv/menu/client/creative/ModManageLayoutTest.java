package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ModManageLayoutTest {
   @Test
   void frameSizesAndCentersWithinBounds() {
      ModManageLayout.Frame large = ModManageLayout.frame(800, 600);
      assertEquals(new ModManageLayout.Frame(220, 110, 360, 380, 230, 138, 340, 18, 162, 183, 466, 468), large);

      ModManageLayout.Frame medium = ModManageLayout.frame(200, 160);
      assertEquals(new ModManageLayout.Frame(12, 10, 176, 140, 22, 38, 156, 18, 62, 83, 126, 128), medium);

      ModManageLayout.Frame tiny = ModManageLayout.frame(100, 100);
      assertEquals(new ModManageLayout.Frame(-20, -20, 140, 140, -10, 8, 120, 18, 32, 53, 96, 98), tiny);
   }

   @Test
   void rowTopsAreCumulativeAndClamped() {
      int[] tops = ModManageLayout.rowTops(new int[]{22, 18, 18, 22});
      assertArrayEquals(new int[]{0, 22, 40, 58, 80}, tops);
      assertEquals(80, ModManageLayout.contentHeight(tops));
      assertEquals(0, ModManageLayout.rowTop(tops, 0));
      assertEquals(40, ModManageLayout.rowTop(tops, 2));
      assertEquals(80, ModManageLayout.rowTop(tops, 4));
      assertEquals(80, ModManageLayout.rowTop(tops, 99));
      assertEquals(0, ModManageLayout.rowTop(tops, -1));

      assertArrayEquals(new int[]{0}, ModManageLayout.rowTops(new int[0]));
      assertEquals(0, ModManageLayout.contentHeight(new int[0]));
      assertEquals(0, ModManageLayout.rowTop(new int[0], 3));
   }

   @Test
   void rowIndexAndScreenPositionFollowScroll() {
      int[] tops = ModManageLayout.rowTops(new int[]{22, 18, 18, 22});
      assertEquals(0, ModManageLayout.rowIndexAt(183, 466, 0, tops, 183));
      assertEquals(0, ModManageLayout.rowIndexAt(183, 466, 0, tops, 204));
      assertEquals(1, ModManageLayout.rowIndexAt(183, 466, 0, tops, 205));
      assertEquals(1, ModManageLayout.rowIndexAt(183, 466, 0, tops, 222));
      assertEquals(2, ModManageLayout.rowIndexAt(183, 466, 0, tops, 223));
      assertEquals(3, ModManageLayout.rowIndexAt(183, 466, 0, tops, 262));
      assertEquals(-1, ModManageLayout.rowIndexAt(183, 466, 0, tops, 263));
      assertEquals(-1, ModManageLayout.rowIndexAt(183, 466, 0, tops, 182));
      assertEquals(-1, ModManageLayout.rowIndexAt(183, 466, 0, tops, 466));
      assertEquals(0, ModManageLayout.rowIndexAt(183, 466, 10, tops, 183));
      assertEquals(1, ModManageLayout.rowIndexAt(183, 466, 10, tops, 195));
      assertEquals(-1, ModManageLayout.rowIndexAt(183, 466, 10, tops, 182));
      assertEquals(-1, ModManageLayout.rowIndexAt(183, 466, 0, new int[]{0}, 183));

      assertEquals(213, ModManageLayout.rowScreenY(183, 10, 40));
      assertEquals(173, ModManageLayout.rowScreenY(183, 0, -10));
   }

   @Test
   void dropLineStaysVisibleAndClampsToContent() {
      assertEquals(183, ModManageLayout.lineY(183, 466, 10, 0));
      assertEquals(273, ModManageLayout.lineY(183, 466, 10, 100));
      assertEquals(465, ModManageLayout.lineY(183, 466, 10, 999));
      assertEquals(183, ModManageLayout.lineY(183, 466, 0, -5));
      assertEquals(100, ModManageLayout.lineY(100, 100, 20, 50));

      assertEquals(80, ModManageLayout.clampContentLine(999, 80));
      assertEquals(0, ModManageLayout.clampContentLine(-1, 80));
      assertEquals(50, ModManageLayout.clampContentLine(50, 80));
   }

   @Test
   void viewHeightNeverBecomesNegative() {
      assertEquals(283, ModManageLayout.viewHeight(183, 466));
      assertEquals(0, ModManageLayout.viewHeight(466, 183));
   }
}
