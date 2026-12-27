package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SidebarFooterGeometryTest {
   @Test
   void footerKeepsTheOriginalLayoutWithSeparatorOnTheLastListRow() {
      int imageHeight = 249;
      assertEquals(215, SidebarFooterGeometry.listHeight(imageHeight));
      assertEquals(222, SidebarFooterGeometry.listBottom(imageHeight));

      SidebarFooterGeometry.Footer footer = SidebarFooterGeometry.footer(imageHeight);
      assertEquals(221, footer.separatorY());
      assertEquals(222, footer.top());
      assertEquals(20, footer.height());
      assertEquals(242, footer.bottom());
      assertEquals(7, imageHeight - footer.bottom());

      // The separator is the last list-viewport pixel, one pixel above the footer row.
      assertEquals(SidebarFooterGeometry.listBottom(imageHeight) - 1, footer.separatorY());
      assertFalse(footer.containsY(footer.separatorY()));
      assertTrue(footer.containsY(footer.top()));
      assertTrue(footer.containsY(footer.bottom() - 1));
      assertFalse(footer.containsY(footer.bottom()));
   }

   @Test
   void footerGeometryScalesWithEveryPanelHeight() {
      int[] heights = {213, 249, 300, 360};

      for (int imageHeight : heights) {
         SidebarFooterGeometry.Footer footer = SidebarFooterGeometry.footer(imageHeight);
         assertEquals(SidebarFooterGeometry.listBottom(imageHeight), footer.top());
         assertEquals(footer.top() - 1, footer.separatorY());
         assertEquals(imageHeight - 7, footer.bottom());
         assertEquals(20, footer.height());
      }
   }

   @Test
   void separatorTouchesOnlyARowWhoseBottomPixelIsOnTheSeparator() {
      int imageHeight = 249;
      int panelTop = 100;
      SidebarFooterGeometry.Footer footer = SidebarFooterGeometry.footer(imageHeight);
      int viewBottomScreen = panelTop + SidebarFooterGeometry.listBottom(imageHeight);

      assertTrue(SidebarFooterGeometry.separatorTouchesRow(viewBottomScreen - 20, 20, panelTop, footer));
      assertFalse(SidebarFooterGeometry.separatorTouchesRow(viewBottomScreen - 40, 20, panelTop, footer));
      assertFalse(SidebarFooterGeometry.separatorTouchesRow(viewBottomScreen - 21, 20, panelTop, footer));
      assertFalse(SidebarFooterGeometry.separatorTouchesRow(viewBottomScreen - 19, 20, panelTop, footer));
   }
}
