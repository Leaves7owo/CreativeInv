package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScrollbarGeometryTest {
   @Test
   void contentThatFitsHasNoScrollbar() {
      assertFalse(ScrollbarGeometry.overflows(100, 100));
      assertFalse(ScrollbarGeometry.overflows(100, 40));
      assertFalse(ScrollbarGeometry.overflows(0, 40));
      assertEquals(0, ScrollbarGeometry.maxScroll(100, 60));

      ScrollbarGeometry.Thumb thumb = ScrollbarGeometry.thumb(20, 100, 60, 999, 12);
      assertEquals(20, thumb.y());
      assertEquals(100, thumb.size());
      assertEquals(0, ScrollbarGeometry.scrollForThumbTop(20, 100, 60, 12, 80));
      assertEquals(0, ScrollbarGeometry.scrollForPointer(20, 100, 60, 12, 45, 5));
   }

   @Test
   void thumbIsProportionalAndClampedToTheTrack() {
      assertTrue(ScrollbarGeometry.overflows(100, 300));
      assertEquals(200, ScrollbarGeometry.maxScroll(100, 300));
      assertEquals(33, ScrollbarGeometry.thumbSize(100, 300, 12));

      assertEquals(new ScrollbarGeometry.Thumb(0, 33), ScrollbarGeometry.thumb(0, 100, 300, -50, 12));
      assertEquals(new ScrollbarGeometry.Thumb(34, 33), ScrollbarGeometry.thumb(0, 100, 300, 100, 12));
      assertEquals(new ScrollbarGeometry.Thumb(67, 33), ScrollbarGeometry.thumb(0, 100, 300, 999, 12));
   }

   @Test
   void thumbPositionRoundTripsToScrollOffset() {
      // view 100 / content 200 gives a 50px thumb and 50px of travel for 100px of scroll.
      for (int scroll : new int[] {0, 25, 50, 75, 100}) {
         ScrollbarGeometry.Thumb thumb = ScrollbarGeometry.thumb(10, 100, 200, scroll, 12);
         int roundTrip = ScrollbarGeometry.scrollForThumbTop(10, 100, 200, 12, thumb.y());
         assertTrue(Math.abs(scroll - roundTrip) <= 1,
               "scroll " + scroll + " came back as " + roundTrip);
      }
   }

   @Test
   void pointerDragKeepsTheGrabbedOffset() {
      // A 50px thumb with 100px of scroll travel: grabbing 5px in, pointer 15px down the track
      // places the thumb top 10px down and therefore scrolls 20px.
      assertEquals(20, ScrollbarGeometry.scrollForPointer(10, 100, 200, 12, 25, 5));
   }

   @Test
   void minimumThumbSizeIsRespectedAndDragClampsAtEnds() {
      assertEquals(12, ScrollbarGeometry.thumbSize(100, 10_000, 12));
      ScrollbarGeometry.Thumb top = ScrollbarGeometry.thumb(5, 100, 10_000, 0, 12);
      ScrollbarGeometry.Thumb bottom = ScrollbarGeometry.thumb(5, 100, 10_000, 99_000, 12);
      assertEquals(5, top.y());
      assertEquals(93, bottom.y());
      assertEquals(12, bottom.size());
      assertEquals(0, ScrollbarGeometry.scrollForPointer(5, 100, 10_000, 12, -500, 5));
      assertEquals(9900, ScrollbarGeometry.scrollForPointer(5, 100, 10_000, 12, 5000, 5));
   }

   @Test
   void zeroHeightViewportIsSafe() {
      assertFalse(ScrollbarGeometry.overflows(0, 10));
      assertEquals(new ScrollbarGeometry.Thumb(7, 0), ScrollbarGeometry.thumb(7, 0, 10, 40, 12));
      assertEquals(0, ScrollbarGeometry.scrollForPointer(7, 0, 10, 12, 40, 5));
   }

   @Test
   void insetTrackKeepsLogicalScrollRange() {
      // A 92px visible track (4px inset top/bottom) inside a 100px viewport with 200px content:
      // the thumb is 46px and travels 46px, while the scroll range stays 0..100.
      assertEquals(46, ScrollbarGeometry.thumbSizeInTrack(92, 100, 200, 12));
      assertEquals(new ScrollbarGeometry.Thumb(14, 46),
            ScrollbarGeometry.thumbInTrack(14, 92, 100, 200, 0, 12));
      assertEquals(new ScrollbarGeometry.Thumb(37, 46),
            ScrollbarGeometry.thumbInTrack(14, 92, 100, 200, 50, 12));
      assertEquals(new ScrollbarGeometry.Thumb(60, 46),
            ScrollbarGeometry.thumbInTrack(14, 92, 100, 200, 100, 12));
      assertEquals(100, ScrollbarGeometry.scrollForThumbTopInTrack(14, 92, 100, 200, 12, 60));
      assertEquals(50, ScrollbarGeometry.scrollForPointerInTrack(14, 92, 100, 200, 12, 42, 5));
      assertEquals(10, ScrollbarGeometry.thumbSizeInTrack(10, 100, 10_000, 20));
   }

   @Test
   void hitTrackUsesTheCentreLineAndVisibleSpan() {
      assertTrue(ScrollbarGeometry.hitTrack(100, 14, 100, 14, 92, 4));
      assertTrue(ScrollbarGeometry.hitTrack(96, 105, 100, 14, 92, 4));
      assertFalse(ScrollbarGeometry.hitTrack(105, 20, 100, 14, 92, 4));
      assertFalse(ScrollbarGeometry.hitTrack(100, 106, 100, 14, 92, 4));
      assertFalse(ScrollbarGeometry.hitTrack(100, 13, 100, 14, 92, 4));
      assertFalse(ScrollbarGeometry.hitTrack(100, 20, 100, 14, 0, 4));
   }

   @Test
   void fullHeightDividerTrackAlignsThumbWithBothEnds() {
      // The sidebar divider is the whole track (no inset): 100px thumb in a 200px viewport.
      assertEquals(100, ScrollbarGeometry.thumbSizeInTrack(200, 200, 400, 20));
      assertEquals(new ScrollbarGeometry.Thumb(7, 100),
            ScrollbarGeometry.thumbInTrack(7, 200, 200, 400, 0, 20));
      assertEquals(new ScrollbarGeometry.Thumb(107, 100),
            ScrollbarGeometry.thumbInTrack(7, 200, 200, 400, 200, 20));
      assertEquals(200, ScrollbarGeometry.scrollForThumbTopInTrack(7, 200, 200, 400, 20, 107));
   }
}
