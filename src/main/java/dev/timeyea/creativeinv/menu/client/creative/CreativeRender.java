package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.screen.reskin.ReskinDraw;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;

/** Small stateless drawing helpers shared by the creative screen and its panels. */
final class CreativeRender {
   private static final Component INVENTORY_TITLE = Component.translatable("container.inventory");

   private CreativeRender() {
   }

   static Component name(CreativeModeTab tab) {
      if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
         return INVENTORY_TITLE;
      }
      // Some mods style their tab titles (for example "§lMT ..." makes the whole
      // title bold). Strip formatting so every sidebar/header label uses the same
      // weight and colour as the theme dictates.
      return Component.literal(ChatFormatting.stripFormatting(tab.getDisplayName().getString()));
   }

   static void well(GuiGraphics g, int x, int y) {
      well(g, x, y, false);
   }

   static void well(GuiGraphics g, int x, int y, boolean alternate) {
      ReskinDraw.containerSlot(g, x, y, alternate);
   }

   static void well(GuiGraphics g, int x, int y, float scale, boolean alternate) {
      if (scale == 1.0F) {
         well(g, x, y, alternate);
      } else {
         g.pose().pushPose();
         g.pose().translate((float)x, (float)y, 0.0F);
         g.pose().scale(scale, scale, 1.0F);
         well(g, 0, 0, alternate);
         g.pose().popPose();
      }
   }

   /** Draws the themed hover fill; bordered styles keep their 1px slot frame visible. */
   static void highlight(GuiGraphics g, int x, int y, int cell, GridStyle style) {
      SlotHighlight.Box box = SlotHighlight.highlightBox(style);
      int color = Theme.current().slots().highlight();
      if (cell == SlotHighlight.SLOT) {
         g.fill(x + box.x(), y + box.y(), x + box.x() + box.width(), y + box.y() + box.height(), color);
      } else {
         float scale = cell / (float)SlotHighlight.SLOT;
         g.pose().pushPose();
         g.pose().translate((float)x, (float)y, 0.0F);
         g.pose().scale(scale, scale, 1.0F);
         g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), color);
         g.pose().popPose();
      }
   }
}
