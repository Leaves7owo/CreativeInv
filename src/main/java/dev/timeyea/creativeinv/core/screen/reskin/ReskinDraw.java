package dev.timeyea.creativeinv.core.screen.reskin;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.SlotStyle;
import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

public final class ReskinDraw {
   public static float hover(AbstractWidget w) {
      if (w instanceof ReskinState st) {
         st.ui$hoverAnim().set(w.active && w.isHoveredOrFocused());
         return st.ui$hoverAnim().get();
      } else {
         return w.active && w.isHoveredOrFocused() ? 1.0F : 0.0F;
      }
   }

   public static float press(AbstractWidget w) {
      boolean down = w.active && w.isHovered() && Minecraft.getInstance().mouseHandler.isLeftPressed();
      if (w instanceof ReskinState st) {
         st.ui$pressAnim().set(down);
         return st.ui$pressAnim().get();
      } else {
         return down ? 1.0F : 0.0F;
      }
   }

   public static void button(GuiGraphics g, AbstractWidget w, int x, int y, int width, int height, float hover, float press) {
      UiDraw.darkFace(g, x, y, width, height, hover, press, w.active, 1.0F);
      if (w.active && w.isFocused() && !w.isHovered()) {
         UiDraw.focusRing(g, x, y, width, height, 1.0F);
      }
   }

   public static void sliderTrack(GuiGraphics g, int x, int y, int w, int h, float value, float hover, boolean active) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int fill = active ? Colors.lerp(p.bg2(), p.surface(), hover) : Colors.withAlpha(p.bg2(), 128);
      int border = active ? Colors.lerp(p.border(), p.borderStrong(), hover) : Colors.withAlpha(p.border(), 128);
      UiDraw.pixelRound(g, x, y, w, h, fill, t.radius());
      int filled = Math.round(4.0F + (w - 8) * Math.max(0.0F, Math.min(1.0F, value)));
      UiDraw.pixelRound(g, x, y, Math.max(4, filled), h, Colors.withAlpha(active ? p.accent() : p.textDim(), 56), t.radius());
      UiDraw.outline(g, x, y, w, h, border, t.radius());
   }

   public static void sliderHandle(GuiGraphics g, int x, int y, int w, int h, float hover, boolean active) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int r = Math.min(2, t.radius());
      UiDraw.pixelRound(g, x, y, w, h, active ? Colors.lerp(p.surfaceActive(), p.textDim(), hover * 0.4F) : p.surface(), r);
      UiDraw.outline(g, x, y, w, h, active ? Colors.lerp(p.borderStrong(), p.accent(), hover) : p.border(), r);
      UiDraw.rect(g, x + w / 2 - 1, y + h / 2 - 3, 2, 6, Colors.withAlpha(active ? Colors.lerp(p.textMuted(), p.accent(), hover) : p.textDim(), 224));
   }

   public static void textField(GuiGraphics g, int x, int y, int w, int h, boolean focused, float hover, boolean active) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int fill = focused ? p.surface() : Colors.lerp(p.bg2(), p.surface(), hover);
      int border = focused ? p.accent() : Colors.lerp(p.border(), p.borderStrong(), hover);
      if (!active) {
         fill = Colors.withAlpha(p.bg2(), 128);
         border = Colors.withAlpha(p.border(), 128);
      }

      UiDraw.pixelRound(g, x, y, w, h, fill, t.radius());
      UiDraw.outline(g, x, y, w, h, border, t.radius());
   }

   public static void checkbox(GuiGraphics g, int x, int y, int size, boolean selected, float hover, boolean focused, boolean active) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int box = Math.max(8, size - 4);
      int bx = x + (size - box) / 2;
      int by = y + (size - box) / 2;
      int fill = selected ? p.accent() : Colors.lerp(p.surface(), p.surfaceHover(), hover);
      int border = selected ? p.accentHover() : Colors.lerp(p.borderStrong(), p.textDim(), hover);
      if (!active) {
         fill = Colors.withAlpha(fill, 112);
         border = Colors.withAlpha(border, 112);
      }

      UiDraw.pixelRound(g, bx, by, box, box, fill, 2);
      UiDraw.outline(g, bx, by, box, box, border, 2);
      if (selected) {
         Icons.draw(g, Icon.CHECK, bx + (box - 8) / 2, by + (box - 8) / 2, 8, p.accentText());
      }

      if (focused) {
         UiDraw.focusRing(g, bx, by, box, box, 1.0F);
      }
   }

   public static void listBackground(GuiGraphics g, int x, int y, int w, int h, boolean inWorld) {
      Theme t = Theme.current();
      UiDraw.rect(g, x, y, w, h, t.panel(t.palette().bg2()));
   }

   public static void listSeparators(GuiGraphics g, int x, int top, int w, int bottom, boolean inWorld) {
      Palette p = Theme.current().palette();
      UiDraw.hline(g, x, top - 1, w, p.border());
      UiDraw.hline(g, x, bottom, w, p.border());
   }

   public static void selection(GuiGraphics g, int x, int y, int w, int h, boolean focused) {
      Theme t = Theme.current();
      Palette p = t.palette();
      UiDraw.pixelRound(g, x, y, w, h, p.surfaceActive(), t.radius());
      UiDraw.outline(g, x, y, w, h, focused ? Colors.withAlpha(p.accent(), 160) : p.borderStrong(), t.radius());
      UiDraw.rect(g, x, y + 2, 2, h - 4, p.accent());
   }

   public static void scrollTrack(GuiGraphics g, int x, int y, int w, int h) {
      Palette p = Theme.current().palette();
      UiDraw.pixelRound(g, x + 1, y, 4, h, Colors.withAlpha(p.surface(), 128), 1);
   }

   public static void scrollThumb(GuiGraphics g, int x, int y, int w, int h) {
      Palette p = Theme.current().palette();
      UiDraw.pixelRound(g, x + 1, y, 4, h, p.borderStrong(), 1);
   }

   public static void menuBackground(GuiGraphics g, int x, int y, int w, int h, boolean inWorld) {
      Theme t = Theme.current();
      if (inWorld) {
         UiDraw.rect(g, x, y, w, h, t.palette().overlay());
      } else {
         UiDraw.rect(g, x, y, w, h, t.bg());
         UiDraw.vignette(g, x, y, w, h, 0.3F);
      }
   }

   public static void transparentBackground(GuiGraphics g, int w, int h) {
      transparentBackground(g, w, h, 1.0F);
   }

   public static void transparentBackground(GuiGraphics g, int w, int h, float fade) {
      UiDraw.rect(g, 0, 0, w, h, Colors.withAlpha(Theme.current().bg(), Math.round(200.0F * fade)));
   }

   public static void panoramaVeil(GuiGraphics g, int w, int h, float fade) {
      if (!(fade <= 0.01F)) {
         UiDraw.rect(g, 0, 0, w, h, Colors.withAlpha(Theme.current().bg(), Math.round(64.0F * fade)));
         UiDraw.vignette(g, 0, 0, w, h, 0.5F * fade);
      }
   }

   public static void containerPanel(GuiGraphics g, int x, int y, int w, int h) {
      Theme t = Theme.current();
      Palette p = t.containerPalette();
      int r = t.containerRadius();
      if (t.panelAlpha() < 255) {
         UiDraw.underlay(g, x, y, w, h, r, 1.0F);
      }

      containerShadow(g, x, y, w, h, r, p);
      UiDraw.pixelRound(g, x, y, w, h, t.panel(p.bg()), r);
      UiDraw.vgradient(g, x + r + 1, y + r + 1, w - 2 * r - 2, Math.min(24, h / 4), Colors.withAlpha(p.surface(), 112), 0);
      UiDraw.hline(g, x + r + 1, y + 1, w - 2 * r - 2, Colors.withAlpha(16777215, 12));
      UiDraw.outline(g, x, y, w, h, p.border(), r);
   }

   private static void containerShadow(GuiGraphics g, int x, int y, int w, int h, int r, Palette p) {
      UiDraw.shadow(g, x, y, w, h, Colors.scaleAlpha(p.shadow(), 0.7F), r);
   }

   public static void containerSlot(GuiGraphics g, int x, int y) {
      containerSlot(g, x, y, false);
   }

   /**
    * Draws an 18x18 item well. {@code alternate} selects the second checkerboard colour;
    * other grid styles ignore it.
    */
   public static void containerSlot(GuiGraphics g, int x, int y, boolean alternate) {
      Theme t = Theme.current();
      SlotStyle s = t.slots();
      switch (t.gridStyle()) {
         case CHECKER -> {
            UiDraw.rect(g, x, y, 18, 18, s.fill(alternate));
         }
         case CARD -> {
            // Borderless 16x16 tile inset into the 18x18 cell: the panel shows through
            // as a 1px margin (2px between neighbours), with only the four corner pixels
            // cut for a restrained 1px rounding.
            UiDraw.pixelRound(g, x + 1, y + 1, 16, 16, s.fill(), 1);
         }
         case BEVEL -> {
            int dark = s.bevelDark();
            int light = s.bevelLight();
            UiDraw.rect(g, x, y, 18, 18, s.fill());
            UiDraw.rect(g, x, y, 18, 1, dark);
            UiDraw.rect(g, x, y, 1, 18, dark);
            UiDraw.rect(g, x, y + 17, 18, 1, light);
            UiDraw.rect(g, x + 17, y, 1, 18, light);
         }
         default -> {
            // SOLID: one flat fill per well, with only its top/left separator drawn here.
            // The block's right/bottom edge is closed once by solidBlockEdges so adjacent
            // wells share a single 1px line instead of stacking two borders.
            UiDraw.rect(g, x, y, 18, 18, s.fill());
            UiDraw.hline(g, x, y, 18, s.border());
            UiDraw.vline(g, x, y, 18, s.border());
         }
      }
   }

   /**
    * Closes the right and bottom edge of a contiguous block of SOLID wells. Together with
    * the per-well top/left lines this produces a uniform 1px separator grid and a 1px outer
    * frame without doubling adjacent borders.
    */
   public static void solidBlockEdges(GuiGraphics g, int x, int y, int w, int h) {
      Theme t = Theme.current();
      if (t.gridStyle() != GridStyle.SOLID) {
         return;
      }
      int border = t.slots().border();
      UiDraw.hline(g, x, y + h, w + 1, border);
      UiDraw.vline(g, x + w, y, h + 1, border);
   }

   public static void containerSlotHighlight(GuiGraphics g, int x, int y, int z) {
      Theme t = Theme.current();
      Palette p = t.containerPalette();
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, z);
      UiDraw.rect(g, x, y, 16, 16, t.slots().highlight());
      UiDraw.outline(g, x - 1, y - 1, 18, 18, Colors.withAlpha(p.accent(), 200), 1);
      UiDraw.outline(g, x - 2, y - 2, 20, 20, Colors.withAlpha(p.accent(), 64), 2);
      g.pose().popPose();
   }

   public static void containerInset(GuiGraphics g, int x, int y, int w, int h) {
      Theme t = Theme.current();
      SlotStyle s = t.slots();
      UiDraw.pixelRound(g, x, y, w, h, s.fill(), 2);
      UiDraw.outline(g, x, y, w, h, s.border(), 2);
      UiDraw.hline(g, x + 2, y + 1, w - 4, s.innerShadow());
      UiDraw.vline(g, x + 1, y + 2, h - 4, s.innerShadow());
   }

   public static void containerArrow(GuiGraphics g, int x, int y) {
      Icons.draw(g, Icon.ARROW_RIGHT, x + 4, y, 14, Theme.current().containerPalette().textDim());
   }

   public static void containerTint(GuiGraphics g, int x, int y, int w, int h) {
      Theme t = Theme.current();
      Palette p = t.containerPalette();
      int r = t.containerRadius();
      UiDraw.pixelRound(g, x, y, w, h, Colors.withAlpha(p.bg(), 212), r);
      UiDraw.outline(g, x, y, w, h, p.border(), r);
   }

   public static void containerTab(GuiGraphics g, int x, int y, int w, int h, boolean selected) {
      Theme t = Theme.current();
      Palette p = t.containerPalette();
      UiDraw.pixelRound(g, x, y, w, h, t.chrome(selected ? p.bg() : p.bg2()), 2);
      UiDraw.outline(g, x, y, w, h, selected ? p.borderStrong() : Colors.withAlpha(p.border(), 192), 2);
      if (selected) {
         UiDraw.rect(g, x + 3, y + 1, w - 6, 2, p.accent());
      }
   }

   public static void containerThumb(GuiGraphics g, int x, int y, int w, int h, boolean enabled) {
      Palette p = Theme.current().containerPalette();
      UiDraw.pixelRound(g, x, y, w, h, enabled ? p.borderStrong() : Colors.withAlpha(p.borderStrong(), 96), 1);
      if (enabled) {
         UiDraw.rect(g, x + 1, y + 1, Math.max(1, w - 2), 1, Colors.withAlpha(16777215, 24));
      }
   }

   public static void tooltipBackground(GuiGraphics g, int x, int y, int w, int h, int z) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int bx = x - 4;
      int by = y - 4;
      int bw = w + 8;
      int bh = h + 8;
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, z);
      UiDraw.popupPlate(g, bx, by, bw, bh, p.surfaceActive(), p.borderStrong(), 0.6F, 1.0F);
      g.pose().popPose();
   }

   public static void tabBar(GuiGraphics g, int x, int y, int w, int h) {
      Theme t = Theme.current();
      Palette p = t.palette();
      UiDraw.rect(g, x, y, w, h, t.chrome(p.bg2()));
      UiDraw.hline(g, x, y + h - 1, w, p.border());
   }

   public static void tab(GuiGraphics g, int x, int y, int w, int h, boolean selected, float hover, boolean focused) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int r = t.radius();
      if (selected) {
         UiDraw.pixelRound(g, x, y + 2, w, h - 2, p.surface(), r);
         UiDraw.outline(g, x, y + 2, w, h - 2, p.borderStrong(), r);
         UiDraw.rect(g, x + 1, y + h - 1, w - 2, 1, p.surface());
         UiDraw.rect(g, x + r + 1, y + 2, w - r * 2 - 2, 2, p.accent());
      } else if (hover > 0.01F) {
         UiDraw.pixelRound(g, x + 1, y + 4, w - 2, h - 6, Colors.scaleAlpha(p.surfaceHover(), hover), r);
      }

      if (focused) {
         UiDraw.rect(g, x + 4, y + h - 3, w - 8, 1, p.accent());
      }
   }

   private ReskinDraw() {
   }
}
