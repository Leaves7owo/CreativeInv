package dev.timeyea.creativeinv.core.gfx;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.theme.Colors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class Icons {
   public static final ResourceLocation ATLAS = ModContext.id("textures/gui/icons.png");

   public static void draw(GuiGraphics g, Icon icon, int x, int y, int color) {
      draw(g, icon, x, y, 16, color);
   }

   public static void draw(GuiGraphics g, Icon icon, int x, int y, int size, int color) {
      float a = Colors.alpha(color) / 255.0F;
      if (!(a <= 0.004F)) {
         RenderSystem.enableBlend();
         g.setColor(Colors.red(color) / 255.0F, Colors.green(color) / 255.0F, Colors.blue(color) / 255.0F, a);
         g.blit(ATLAS, x, y, size, size, icon.u(), icon.v(), 16, 16, 256, Icon.rows() * 16);
         g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.disableBlend();
      }
   }

   private Icons() {
   }
}
