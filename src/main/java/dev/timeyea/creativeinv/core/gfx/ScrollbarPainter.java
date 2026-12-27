package dev.timeyea.creativeinv.core.gfx;

import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared drawing for vertical scrollbar thumbs. Panels, grids and pickers use the 4px pill variant;
 * the sidebar uses a line-integrated thumb that sits on its 1px divider so both variants share the
 * same scroll geometry and hit testing.
 */
public final class ScrollbarPainter {
   public static final int THUMB_WIDTH = 4;
   public static final int MIN_THUMB = 20;
   public static final int TRACK_INSET = 4;
   public static final int HIT_HALF_WIDTH = 4;
   private static final int DIVIDER_IDLE_WIDTH = 1;
   private static final int DIVIDER_ACTIVE_WIDTH = 3;
   private static final float IDLE_ALPHA = 0.62F;

   private ScrollbarPainter() {
   }

   public static void draw(GuiGraphics g, Theme theme, Palette palette, int centerX,
         int thumbY, int thumbSize, boolean hovered, boolean dragging) {
      draw(g, theme, palette, centerX, thumbY, thumbSize, hovered, dragging, 1.0F);
   }

   public static void draw(GuiGraphics g, Theme theme, Palette palette, int centerX,
         int thumbY, int thumbSize, boolean hovered, boolean dragging, float opacity) {
      if (thumbSize <= 0 || opacity <= 0.0F) {
         return;
      }
      float alpha = Math.max(0.0F, Math.min(1.0F, opacity));
      int radius = theme.isVanilla() ? 0 : 2;
      int x = centerX - THUMB_WIDTH / 2;
      boolean active = hovered || dragging;
      if (active) {
         int glowAlpha = Math.round((dragging ? 64 : 44) * alpha);
         UiDraw.pixelRound(g, x - 1, thumbY - 1, THUMB_WIDTH + 2, thumbSize + 2,
               Colors.withAlpha(palette.accent(), glowAlpha), radius == 0 ? 0 : radius + 1);
      }
      int color = active
            ? Colors.scaleAlpha(palette.accent(), alpha)
            : Colors.scaleAlpha(palette.borderStrong(), IDLE_ALPHA * alpha);
      UiDraw.pixelRound(g, x, thumbY, THUMB_WIDTH, thumbSize, color, radius);
   }

   /**
    * Draws a sidebar thumb directly over its divider line. Idle is the same 1px width as the
    * divider; hover/drag widen horizontally only, keeping the vertical extent aligned with the
    * divider ends even at the scroll extremes.
    */
   public static void drawDivider(GuiGraphics g, Palette palette, int centerX,
         int thumbY, int thumbSize, boolean hovered, boolean dragging) {
      if (thumbSize <= 0) {
         return;
      }
      boolean active = hovered || dragging;
      int width = active ? DIVIDER_ACTIVE_WIDTH : DIVIDER_IDLE_WIDTH;
      int x = centerX - width / 2;
      int color = active ? palette.accent() : palette.borderStrong();
      g.fill(x, thumbY, x + width, thumbY + thumbSize, color);
   }
}
