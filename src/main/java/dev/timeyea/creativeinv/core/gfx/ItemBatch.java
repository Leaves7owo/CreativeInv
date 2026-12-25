package dev.timeyea.creativeinv.core.gfx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * Item collection used by the CreativeInv screens to render a list of item stacks.
 *
 * <p>Rendering used to be batched: all 2D models were queued, then all 3D block models,
 * with the GUI flat/3D light state being switched around the individual buffer flushes.
 * That did not match the vanilla {@code GuiGraphics#renderItem} path, which sets up the
 * light state per item and flushes each item on its own, and made 3D block items show
 * their faces lit from the wrong direction (dark left/right, bright bottom).
 *
 * <p>Every stack is handed to the vanilla {@code GuiGraphics#renderItem} path, one item
 * at a time. This keeps the light/shader state identical to the vanilla creative
 * inventory and fixes the shading.</p>
 */
public final class ItemBatch {
   private final List<ItemStack> stacks = new ArrayList<>();
   private float[] xs = new float[64];
   private float[] ys = new float[64];
   private float[] scales = new float[64];

   public void add(ItemStack stack, int x, int y) {
      add(stack, (float)x, (float)y, 1.0F);
   }

   public void add(ItemStack stack, float x, float y, float scale) {
      if (!stack.isEmpty()) {
         int i = this.stacks.size();
         if (i == this.xs.length) {
            this.xs = Arrays.copyOf(this.xs, i * 2);
            this.ys = Arrays.copyOf(this.ys, i * 2);
            this.scales = Arrays.copyOf(this.scales, i * 2);
         }

         this.stacks.add(stack);
         this.xs[i] = x;
         this.ys[i] = y;
         this.scales[i] = scale;
      }
   }

   public void draw(GuiGraphics g, Font font) {
      int n = this.stacks.size();
      if (n == 0) {
         return;
      }

      try {
         for (int i = 0; i < n; i++) {
            ItemStack stack = this.stacks.get(i);
            if (stack == null || stack.isEmpty()) {
               continue;
            }

            float x = this.xs[i];
            float y = this.ys[i];
            float scale = this.scales[i];
            if (scale == 1.0F) {
               int ix = Math.round(x);
               int iy = Math.round(y);
               g.renderItem(stack, ix, iy);
               g.renderItemDecorations(font, stack, ix, iy);
            } else {
               g.pose().pushPose();
               g.pose().translate(x, y, 0.0F);
               g.pose().scale(scale, scale, 1.0F);
               g.renderItem(stack, 0, 0);
               g.renderItemDecorations(font, stack, 0, 0);
               g.pose().popPose();
            }
         }
      } finally {
         this.stacks.clear();
      }
   }
}
