package dev.timeyea.creativeinv.core.widget.popup;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.timeyea.creativeinv.core.gfx.Anim;
import dev.timeyea.creativeinv.core.gfx.Ease;
import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.Theme;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class Popups {
   private static final Deque<Popup> STACK = new ArrayDeque<>();
   private static final List<Popup> CLOSING = new ArrayList<>();
   private static final Anim dim = new Anim(0.0F, 160, Ease.OUT_CUBIC);
   @Nullable
   private static Screen owner;
   private static int seenW;
   private static int seenH;

   public static void open(Popup popup) {
      Screen current = Minecraft.getInstance().screen;
      if (owner != null && owner != current) {
         closeAll();
      }
      STACK.push(popup);
      owner = current;
      if (popup.isModal()) {
         dim.set(1.0F);
      }
   }

   public static void close(Popup popup) {
      if (STACK.remove(popup)) {
         popup.onClose();
         if (popup.beginClose()) {
            CLOSING.add(popup);
         }
      }

      if (STACK.stream().noneMatch(Popup::isModal)) {
         dim.set(0.0F);
      }
   }

   public static void closeTop() {
      Popup p = STACK.peek();
      if (p != null) {
         close(p);
      }
   }

   public static void closeAll() {
      while (!STACK.isEmpty()) {
         close(STACK.peek());
      }

      CLOSING.clear();
      dim.snap(0.0F);
      owner = null;
   }

   @Nullable
   public static Popup top() {
      return STACK.peek();
   }

   public static boolean any() {
      return !STACK.isEmpty();
   }

   public static boolean isOpen(Popup popup) {
      return STACK.contains(popup);
   }

   public static void render(GuiGraphics g, int mouseX, int mouseY, float partialTick, int w, int h) {
      if (STACK.isEmpty() && CLOSING.isEmpty() && dim.get() <= 0.01F) {
         return;
      }
      if (w != seenW || h != seenH) {
         seenW = w;
         seenH = h;
         for (Popup p : STACK) {
            p.onResized(w, h);
         }
         for (Popup p : CLOSING) {
            p.onResized(w, h);
         }
      }
      float d = dim.get();
      CLOSING.removeIf(Popup::closeFinished);
      boolean any = !STACK.isEmpty() || !CLOSING.isEmpty();
      if (!(d <= 0.01F) || any) {
         newLayer(g);
         if (d > 0.01F) {
            g.fill(0, 0, w, h, Colors.scaleAlpha(Theme.current().palette().overlay(), d));
         }

         if (any) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);

            for (Popup p : CLOSING) {
               p.render(g, -1, -1, partialTick);
            }

            Popup[] arr = STACK.toArray(new Popup[0]);

            for (int i = arr.length - 1; i >= 0; i--) {
               if (i < arr.length - 1 || !CLOSING.isEmpty()) {
                  newLayer(g);
               }

               arr[i].render(g, mouseX, mouseY, partialTick);
            }

            g.pose().popPose();
            newLayer(g);
         }
      }
   }

   private static void newLayer(GuiGraphics g) {
      g.flush();
      RenderSystem.clear(256, Minecraft.ON_OSX);
   }

   public static boolean mouseClicked(double mx, double my, int button) {
      Popup p = STACK.peek();
      if (p == null) {
         return false;
      }

      if (p.contains(mx, my)) {
         p.mouseClicked(mx, my, button);
         return true;
      }

      if (p.isModal()) {
         return true;
      }

      close(p);
      return true;
   }

   public static boolean mouseReleased(double mx, double my, int button) {
      Popup p = STACK.peek();
      return p != null && (p.mouseReleased(mx, my, button) || p.isModal());
   }

   public static boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      Popup p = STACK.peek();
      return p != null && (p.mouseDragged(mx, my, button, dx, dy) || p.isModal());
   }

   public static boolean mouseScrolled(double mx, double my, double sy) {
      double sx = 0.0;
      Popup p = STACK.peek();
      if (p == null) {
         return false;
      }

      if (!p.contains(mx, my) && !p.isModal()) {
         return false;
      }

      p.mouseScrolled(mx, my, sy);
      return true;
   }

   public static boolean keyPressed(int key, int scan, int mods) {
      Popup p = STACK.peek();
      if (p == null) {
         return false;
      } else if (p.keyPressed(key, scan, mods)) {
         return true;
      } else if (key == 256) {
         close(p);
         return true;
      } else {
         return p.isModal();
      }
   }

   public static boolean charTyped(char c, int mods) {
      Popup p = STACK.peek();
      return p != null && (p.charTyped(c, mods) || p.isModal());
   }

   private Popups() {
   }
}
