package dev.timeyea.creativeinv.core.gfx;

/**
 * Pure geometry for a vertical scrollbar. The visible track may be inset independently from the
 * logical viewport (for example the sidebar draws its thumb on the divider, a few pixels inside the
 * scroll area). Scroll positions are in content pixels.
 */
public final class ScrollbarGeometry {
   public record Thumb(int y, int size) {
   }

   private ScrollbarGeometry() {
   }

   public static boolean overflows(int viewSize, int contentSize) {
      return viewSize > 0 && contentSize > viewSize;
   }

   public static int maxScroll(int viewSize, int contentSize) {
      return Math.max(0, contentSize - viewSize);
   }

   public static int thumbSize(int viewSize, int contentSize, int minSize) {
      return thumbSizeInTrack(viewSize, viewSize, contentSize, minSize);
   }

   /** Thumb size inside a visible track that may be shorter than the logical viewport. */
   public static int thumbSizeInTrack(int trackSize, int viewSize, int contentSize, int minSize) {
      if (!overflows(viewSize, contentSize)) {
         return Math.max(0, trackSize);
      }
      int limit = Math.max(1, minSize);
      long scaled = (long)trackSize * viewSize / contentSize;
      int size = (int)Math.max(limit, scaled);
      return Math.min(Math.max(0, trackSize), size);
   }

   public static Thumb thumb(int trackTop, int viewSize, int contentSize, int scroll, int minSize) {
      return thumbInTrack(trackTop, viewSize, viewSize, contentSize, scroll, minSize);
   }

   /**
    * Thumb position and size inside a visible track of {@code trackSize} pixels while scroll
    * limits still use the real viewport {@code viewSize}.
    */
   public static Thumb thumbInTrack(int trackTop, int trackSize, int viewSize, int contentSize,
         int scroll, int minSize) {
      if (!overflows(viewSize, contentSize)) {
         return new Thumb(trackTop, Math.max(0, trackSize));
      }
      int size = thumbSizeInTrack(trackSize, viewSize, contentSize, minSize);
      int travel = Math.max(0, trackSize - size);
      int max = maxScroll(viewSize, contentSize);
      int clamped = Math.max(0, Math.min(max, scroll));
      int offset = max == 0 ? 0 : (int)Math.round((double)travel * clamped / max);
      return new Thumb(trackTop + offset, size);
   }

   /** Converts a thumb top (screen/track coordinates) back into a content scroll offset. */
   public static int scrollForThumbTop(int trackTop, int viewSize, int contentSize, int minSize, int thumbTop) {
      return scrollForThumbTopInTrack(trackTop, viewSize, viewSize, contentSize, minSize, thumbTop);
   }

   public static int scrollForThumbTopInTrack(int trackTop, int trackSize, int viewSize, int contentSize,
         int minSize, int thumbTop) {
      if (!overflows(viewSize, contentSize)) {
         return 0;
      }
      int size = thumbSizeInTrack(trackSize, viewSize, contentSize, minSize);
      int travel = Math.max(0, trackSize - size);
      if (travel == 0) {
         return 0;
      }
      int offset = Math.max(0, Math.min(travel, thumbTop - trackTop));
      return (int)Math.round((double)offset * maxScroll(viewSize, contentSize) / travel);
   }

   /** Scroll offset for a click on the track; the thumb is centred on the pointer. */
   public static int scrollForPointer(int trackTop, int viewSize, int contentSize, int minSize,
         int pointerY, int pointerGrab) {
      return scrollForPointerInTrack(trackTop, viewSize, viewSize, contentSize, minSize, pointerY, pointerGrab);
   }

   public static int scrollForPointerInTrack(int trackTop, int trackSize, int viewSize, int contentSize,
         int minSize, int pointerY, int pointerGrab) {
      if (!overflows(viewSize, contentSize)) {
         return 0;
      }
      return scrollForThumbTopInTrack(trackTop, trackSize, viewSize, contentSize, minSize, pointerY - pointerGrab);
   }

   /** Whether a pointer is inside the interactive strip around a scrollbar's centre line. */
   public static boolean hitTrack(int x, int y, int centerX, int trackTop, int trackSize, int halfWidth) {
      return trackSize > 0 && halfWidth >= 0
            && Math.abs(x - centerX) <= halfWidth
            && y >= trackTop && y < trackTop + trackSize;
   }
}
