package dev.timeyea.creativeinv.core.gfx;

import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * Shared drag feedback rendering so the sidebar and the management panel show the same
 * source highlight, insertion line and floating ghost.
 */
public final class DragFeedback {
   private static final int LINE_THICKNESS = 2;
   private static final int CAP_WIDTH = 2;
   private static final int CAP_HEIGHT = 5;

   private DragFeedback() {
   }

   public static int sourceFill(Palette p) {
      return Colors.mix(p.surfaceActive(), p.accent(), 0.22F);
   }

   public static void drawSource(GuiGraphics g, Theme t, Palette p, int x, int y, int w, int h) {
      if (t.isVanilla()) {
         UiDraw.outline(g, x, y, w, h, p.accent(), 0);
         UiDraw.rect(g, x, y + 1, 2, h - 2, p.accent());
      } else {
         int radius = Math.max(0, t.radius());
         UiDraw.outline(g, x, y, w, h, p.accent(), radius);
         UiDraw.rect(g, x, y + 3, 2, h - 6, p.accent());
      }
   }

   /** A light 2 px line with compact 2x5 px end caps; kept inside the given horizontal bounds. */
   public static void drawInsertionLine(GuiGraphics g, int x, int lineY, int width, Palette p) {
      int safeWidth = Math.max(CAP_WIDTH * 2, width);
      UiDraw.rect(g, x, lineY - (LINE_THICKNESS - 1), safeWidth, LINE_THICKNESS, p.accent());
      UiDraw.rect(g, x, lineY - (CAP_HEIGHT - 1) / 2, CAP_WIDTH, CAP_HEIGHT, p.accent());
      UiDraw.rect(g, x + safeWidth - CAP_WIDTH, lineY - (CAP_HEIGHT - 1) / 2, CAP_WIDTH, CAP_HEIGHT, p.accent());
   }

   public static void drawGhost(
         GuiGraphics g,
         Font font,
         Theme t,
         Palette p,
         Component label,
         @Nullable ItemStack icon,
         boolean showIcon,
         double mouseX,
         double mouseY) {
      FormattedCharSequence shown = UiDraw.truncate(label, 140);
      int iconPart = showIcon ? 16 + 5 : 0;
      int h = showIcon ? 22 : 20;
      int w = 8 + iconPart + font.width(shown) + 8;
      int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
      int sh = Minecraft.getInstance().getWindow().getGuiScaledHeight();
      int gx = clampDouble(mouseX + 12.0, 4, Math.max(4, sw - w - 4));
      int gy = clampDouble(mouseY + 12.0, 4, Math.max(4, sh - h - 4));
      int radius = t.isVanilla() ? 0 : Math.min(3, Math.max(0, t.radius()));
      UiDraw.pixelRound(g, gx, gy, w, h, Colors.withAlpha(Colors.mix(p.surface(), p.accent(), 0.12F), 238), radius);
      UiDraw.outline(g, gx, gy, w, h, p.accent(), radius);
      UiDraw.rect(g, gx + 1, gy + 3, 2, h - 6, p.accent());
      if (showIcon) {
         if (icon == null || icon.isEmpty()) {
            Icons.draw(g, Icon.MODS, gx + 6, gy + 3, 16, p.textMuted());
         } else {
            g.renderItem(icon, gx + 6, gy + 3);
         }
      }
      g.drawString(font, shown, gx + 6 + iconPart, UiDraw.textY(gy, h), p.text(), t.textShadow());
   }

   private static int clampDouble(double value, int min, int max) {
      return Math.max(min, Math.min(max, (int)Math.round(value)));
   }
}
