package dev.timeyea.creativeinv.menu.client.creative;

/**
 * Pure geometry for the sidebar list viewport and its fixed settings footer.
 * All coordinates are relative to the screen origin, like {@link CreativeLayout}.
 *
 * <p>The footer starts exactly where the list viewport ends, preserving the original
 * layout. The footer separator occupies the last viewport pixel (one pixel above the
 * interactive footer row), so a selected row touching the footer may overlap it. The
 * screen uses {@link #separatorTouchesRow} to draw that pixel in the selection frame
 * color instead of the normal separator color.</p>
 */
public final class SidebarFooterGeometry {
   /** Top inset shared by the sidebar list and the panel content. */
   public static final int LIST_TOP = 7;
   /** Bottom inset below the footer row. */
   public static final int FOOTER_PADDING = 7;

   public record Footer(int separatorY, int top, int height) {
      public int bottom() {
         return this.top + this.height;
      }

      /** Whether a screen-relative Y coordinate is inside the interactive footer row. */
      public boolean containsY(int y) {
         return y >= this.top && y < this.bottom();
      }
   }

   private SidebarFooterGeometry() {
   }

   /** Height of the scrollable sidebar list viewport. */
   public static int listHeight(int imageHeight) {
      return imageHeight - LIST_TOP - FOOTER_PADDING - CreativeLayout.FOOT_H;
   }

   /** Exclusive bottom edge of the list viewport, which is also the footer top. */
   public static int listBottom(int imageHeight) {
      return LIST_TOP + listHeight(imageHeight);
   }

   /**
    * Footer geometry for the given panel height. The separator is the last pixel of the
    * list viewport and sits immediately above the interactive footer row.
    */
   public static Footer footer(int imageHeight) {
      int top = listBottom(imageHeight);
      return new Footer(top - 1, top, CreativeLayout.FOOT_H);
   }

   /** Whether a row's bottom pixel covers the footer separator in screen coordinates. */
   public static boolean separatorTouchesRow(int rowTop, int rowHeight, int panelTop, Footer footer) {
      return rowTop + rowHeight - 1 == panelTop + footer.separatorY();
   }
}
