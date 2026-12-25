package dev.timeyea.creativeinv.core.port.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;

public final class GuiSprites {
   private static final GuiSprites.Scaling STRETCH = new GuiSprites.Stretch();
   private static final Map<ResourceLocation, GuiSprites.Sprite> REGIONS = new HashMap<>();
   private static final Map<ResourceLocation, GuiSprites.Painter> PAINTED = new HashMap<>();
   private static final Map<ResourceLocation, Optional<GuiSprites.Sprite>> CACHE = new HashMap<>();
   private static final Set<ResourceLocation> MISSING_LOGGED = new HashSet<>();
   private static boolean listening;

   public static void region(ResourceLocation id, ResourceLocation texture, int u, int v, int width, int height, int textureWidth, int textureHeight) {
      region(id, texture, u, v, width, height, textureWidth, textureHeight, STRETCH);
   }

   public static void region(
      ResourceLocation id, ResourceLocation texture, int u, int v, int width, int height, int textureWidth, int textureHeight, GuiSprites.Scaling scaling
   ) {
      REGIONS.put(id, new GuiSprites.Sprite(texture, u, v, width, height, textureWidth, textureHeight, scaling));
      CACHE.remove(id);
   }

   public static void painted(ResourceLocation id, GuiSprites.Painter painter) {
      PAINTED.put(id, painter);
      CACHE.remove(id);
   }

   private static void frame(GuiGraphics g, int x, int y, int w, int h, int border) {
      g.fill(x, y, x + w, y + h, border);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, -16777216);
   }

   private static void mc(String sprite, String texture, int u, int v, int w, int h, GuiSprites.Scaling scaling) {
      region(new ResourceLocation(sprite), new ResourceLocation("textures/gui/" + texture + ".png"), u, v, w, h, 256, 256, scaling);
   }

   private static void mc(String sprite, String texture, int u, int v, int w, int h) {
      mc(sprite, texture, u, v, w, h, STRETCH);
   }

   private static void vanilla() {
      GuiSprites.Scaling button = new GuiSprites.NineSlice(200, 20, 3, 3, 3, 3);
      mc("widget/button_disabled", "widgets", 0, 46, 200, 20, button);
      mc("widget/button", "widgets", 0, 66, 200, 20, button);
      mc("widget/button_highlighted", "widgets", 0, 86, 200, 20, button);
      GuiSprites.Scaling slider = new GuiSprites.NineSlice(200, 20, 4, 4, 4, 4);
      mc("widget/slider", "slider", 0, 0, 200, 20, slider);
      mc("widget/slider_highlighted", "slider", 0, 20, 200, 20, slider);
      mc("widget/slider_handle", "slider", 0, 40, 200, 20, slider);
      mc("widget/slider_handle_highlighted", "slider", 0, 60, 200, 20, slider);
      ResourceLocation checkbox = new ResourceLocation("textures/gui/checkbox.png");
      region(new ResourceLocation("widget/checkbox"), checkbox, 0, 0, 20, 20, 64, 64);
      region(new ResourceLocation("widget/checkbox_highlighted"), checkbox, 20, 0, 20, 20, 64, 64);
      region(new ResourceLocation("widget/checkbox_selected"), checkbox, 0, 20, 20, 20, 64, 64);
      region(new ResourceLocation("widget/checkbox_selected_highlighted"), checkbox, 20, 20, 20, 20, 64, 64);
      GuiSprites.Scaling tab = new GuiSprites.NineSlice(130, 24, 2, 2, 2, 0);
      ResourceLocation tabs = new ResourceLocation("textures/gui/tab_button.png");
      region(new ResourceLocation("widget/tab_selected"), tabs, 0, 0, 130, 24, 256, 256, tab);
      region(new ResourceLocation("widget/tab_selected_highlighted"), tabs, 0, 24, 130, 24, 256, 256, tab);
      region(new ResourceLocation("widget/tab"), tabs, 0, 48, 130, 24, 256, 256, tab);
      region(new ResourceLocation("widget/tab_highlighted"), tabs, 0, 72, 130, 24, 256, 256, tab);
      painted(new ResourceLocation("widget/text_field"), (g, x, y, z, w, h) -> frame(g, x, y, w, h, -6250336));
      painted(new ResourceLocation("widget/text_field_highlighted"), (g, x, y, z, w, h) -> frame(g, x, y, w, h, -1));
      mc("container/slot", "container/generic_54", 7, 17, 18, 18);
      mc("hud/experience_bar_background", "icons", 0, 64, 182, 5);
      mc("hud/experience_bar_progress", "icons", 0, 69, 182, 5);
      mc("hud/heart/container", "icons", 16, 0, 9, 9);
      mc("hud/heart/full", "icons", 52, 0, 9, 9);
      mc("hud/heart/half", "icons", 61, 0, 9, 9);
      mc("hud/heart/hardcore_full", "icons", 52, 45, 9, 9);
      mc("hud/heart/hardcore_half", "icons", 61, 45, 9, 9);
      mc("hud/heart/container_hardcore", "icons", 16, 45, 9, 9);
      mc("hud/heart/absorbing_full", "icons", 160, 0, 9, 9);
      mc("hud/heart/absorbing_half", "icons", 169, 0, 9, 9);
      mc("hud/armor_empty", "icons", 16, 9, 9, 9);
      mc("hud/armor_half", "icons", 25, 9, 9, 9);
      mc("hud/armor_full", "icons", 34, 9, 9, 9);
      mc("hud/food_empty", "icons", 16, 27, 9, 9);
      mc("hud/food_half", "icons", 61, 27, 9, 9);
      mc("hud/food_full", "icons", 52, 27, 9, 9);
      mc("hud/air", "icons", 16, 18, 9, 9);
      mc("hud/air_bursting", "icons", 25, 18, 9, 9);
      mc("hud/crosshair", "icons", 0, 0, 15, 15);
      mc("hud/hotbar", "widgets", 0, 0, 182, 22);
      mc("hud/hotbar_selection", "widgets", 0, 22, 24, 23);
      mc("advancements/task_frame_obtained", "advancements/widgets", 0, 128, 26, 26);
      mc("advancements/challenge_frame_obtained", "advancements/widgets", 26, 128, 26, 26);
      mc("advancements/goal_frame_obtained", "advancements/widgets", 52, 128, 26, 26);
      mc("advancements/task_frame_unobtained", "advancements/widgets", 0, 154, 26, 26);
      mc("advancements/challenge_frame_unobtained", "advancements/widgets", 26, 154, 26, 26);
      mc("advancements/goal_frame_unobtained", "advancements/widgets", 52, 154, 26, 26);
      mc("advancements/box_obtained", "advancements/widgets", 0, 0, 200, 26);
      mc("advancements/box_unobtained", "advancements/widgets", 0, 26, 200, 26);
      mc("advancements/title_box", "advancements/widgets", 0, 52, 200, 26, new GuiSprites.NineSlice(200, 26, 10, 10, 10, 10));
   }

   public static void blitSprite(GuiGraphics g, ResourceLocation sprite, int x, int y, int width, int height) {
      blitSprite(g, sprite, x, y, 0, width, height);
   }

   public static void blitSprite(GuiGraphics g, ResourceLocation sprite, int x, int y, int blitOffset, int width, int height) {
      if (width > 0 && height > 0) {
         GuiSprites.Sprite s = sprite(sprite);
         if (s == null) {
            GuiSprites.Painter painter = PAINTED.get(sprite);
            if (painter != null) {
               painter.paint(g, x, y, blitOffset, width, height);
            }
         } else {
            if (s.scaling() instanceof GuiSprites.Tile t) {
               tiled(g, s, x, y, blitOffset, width, height, 0, 0, t.width(), t.height(), t.width(), t.height());
            } else if (s.scaling() instanceof GuiSprites.NineSlice n) {
               nineSliced(g, s, n, x, y, blitOffset, width, height);
            } else {
               blit(g, s, 0, 0, s.width(), s.height(), x, y, blitOffset, width, height);
            }
         }
      }
   }

   public static void blitSprite(GuiGraphics g, ResourceLocation sprite, int textureWidth, int textureHeight, int u, int v, int x, int y, int width, int height) {
      blitSprite(g, sprite, textureWidth, textureHeight, u, v, x, y, 0, width, height);
   }

   public static void blitSprite(
      GuiGraphics g, ResourceLocation sprite, int textureWidth, int textureHeight, int u, int v, int x, int y, int blitOffset, int width, int height
   ) {
      GuiSprites.Sprite s = sprite(sprite);
      if (s != null && width > 0 && height > 0) {
         if (s.scaling() instanceof GuiSprites.Stretch) {
            float sx = (float)s.width() / textureWidth;
            float sy = (float)s.height() / textureHeight;
            blitF(g, s, u * sx, v * sy, width * sx, height * sy, x, y, blitOffset, width, height);
         } else {
            blitSprite(g, sprite, x, y, blitOffset, width, height);
         }
      }
   }

   @Nullable
   public static GuiSprites.Sprite sprite(ResourceLocation id) {
      listen();
      Optional<GuiSprites.Sprite> cached = CACHE.get(id);
      if (cached != null) {
         return cached.orElse(null);
      }

      GuiSprites.Sprite found = fromFile(id);
      if (found == null) {
         found = REGIONS.get(id);
      }

      CACHE.put(id, Optional.ofNullable(found));
      if (found == null && !PAINTED.containsKey(id) && MISSING_LOGGED.add(id)) {
          LoggerFactory.getLogger("CreativeInv").warn("[CreativeInv] no GUI sprite {} on 1.20.1 (no textures/gui/sprites file and no region in GuiSprites)", id);
      }

      return found;
   }

   public static void reload() {
      CACHE.clear();
      MISSING_LOGGED.clear();
   }

   private static void listen() {
      if (!listening) {
         if (Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager reloadable) {
            listening = true;
            reloadable.registerReloadListener((ResourceManagerReloadListener)manager -> reload());
         }
      }
   }

   @Nullable
   private static GuiSprites.Sprite fromFile(ResourceLocation id) {
      ResourceManager resources = Minecraft.getInstance().getResourceManager();
      ResourceLocation file = new ResourceLocation(id.getNamespace(), "textures/gui/sprites/" + id.getPath() + ".png");
      Optional<Resource> png = resources.getResource(file);
      if (png.isEmpty()) {
         return null;
      }

      int w;
      int h;
      try (
         InputStream in = png.get().open();
         DataInputStream data = new DataInputStream(in);
      ) {
         data.skipBytes(16);
         w = data.readInt();
         h = data.readInt();
      } catch (Exception e) {
         return null;
      }

      if (w > 0 && h > 0) {
         GuiSprites.Scaling scaling = STRETCH;
         Optional<Resource> meta = resources.getResource(new ResourceLocation(file.getNamespace(), file.getPath() + ".mcmeta"));
         if (meta.isPresent()) {
            try (BufferedReader reader = meta.get().openAsReader()) {
               scaling = scaling(JsonParser.parseReader(reader), scaling);
            } catch (Exception var18) {
            }
         }

         return new GuiSprites.Sprite(file, 0, 0, w, h, w, h, scaling);
      } else {
         return null;
      }
   }

   private static GuiSprites.Scaling scaling(JsonElement root, GuiSprites.Scaling fallback) {
      if (root.isJsonObject() && root.getAsJsonObject().has("gui")) {
         JsonObject gui = root.getAsJsonObject().getAsJsonObject("gui");
         if (!gui.has("scaling")) {
            return fallback;
         }

         JsonObject s = gui.getAsJsonObject("scaling");
         String type = s.has("type") ? s.get("type").getAsString() : "stretch";
         if (type.equals("tile")) {
            return new GuiSprites.Tile(s.get("width").getAsInt(), s.get("height").getAsInt());
         }

         if (type.equals("nine_slice")) {
            JsonElement border = s.get("border");
            int l;
            int t;
            int r;
            int b;
            if (border.isJsonObject()) {
               JsonObject o = border.getAsJsonObject();
               l = o.get("left").getAsInt();
               t = o.get("top").getAsInt();
               r = o.get("right").getAsInt();
               b = o.get("bottom").getAsInt();
            } else {
               l = t = r = b = border.getAsInt();
            }

            return new GuiSprites.NineSlice(s.get("width").getAsInt(), s.get("height").getAsInt(), l, t, r, b);
         } else {
            return fallback;
         }
      } else {
         return fallback;
      }
   }

   private static void blit(GuiGraphics g, GuiSprites.Sprite s, int su, int sv, int sw, int sh, int x, int y, int z, int w, int h) {
      blitF(g, s, su, sv, sw, sh, x, y, z, w, h);
   }

   private static void blitF(GuiGraphics g, GuiSprites.Sprite s, float su, float sv, float sw, float sh, int x, int y, int z, int w, int h) {
      RenderSystem.enableBlend();
      if (z == 0) {
         g.blit(
            s.texture(), x, y, w, h, s.u() + su, s.v() + sv, Math.max(1, Math.round(sw)), Math.max(1, Math.round(sh)), s.textureWidth(), s.textureHeight()
         );
      } else {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, z);
         g.blit(
            s.texture(), x, y, w, h, s.u() + su, s.v() + sv, Math.max(1, Math.round(sw)), Math.max(1, Math.round(sh)), s.textureWidth(), s.textureHeight()
         );
         g.pose().popPose();
      }
   }

   private static void tiled(
      GuiGraphics g, GuiSprites.Sprite s, int x, int y, int z, int w, int h, int su, int sv, int tileW, int tileH, int nominalW, int nominalH
   ) {
      if (w > 0 && h > 0 && tileW > 0 && tileH > 0) {
         float fx = (float)s.width() / nominalW;
         float fy = (float)s.height() / nominalH;

         for (int dx = 0; dx < w; dx += tileW) {
            int pw = Math.min(tileW, w - dx);

            for (int dy = 0; dy < h; dy += tileH) {
               int ph = Math.min(tileH, h - dy);
               blitF(g, s, su * fx, sv * fy, pw * fx, ph * fy, x + dx, y + dy, z, pw, ph);
            }
         }
      }
   }

   private static void nineSliced(GuiGraphics g, GuiSprites.Sprite s, GuiSprites.NineSlice n, int x, int y, int z, int w, int h) {
      int nw = n.width();
      int nh = n.height();
      int l = Math.min(n.left(), w / 2);
      int r = Math.min(n.right(), w / 2);
      int t = Math.min(n.top(), h / 2);
      int b = Math.min(n.bottom(), h / 2);
      float fx = (float)s.width() / nw;
      float fy = (float)s.height() / nh;
      if (w == nw && h == nh) {
         blit(g, s, 0, 0, s.width(), s.height(), x, y, z, w, h);
      } else if (h == nh) {
         blitF(g, s, 0.0F, 0.0F, l * fx, nh * fy, x, y, z, l, h);
         tiled(g, s, x + l, y, z, w - l - r, h, l, 0, nw - l - r, nh, nw, nh);
         blitF(g, s, (nw - r) * fx, 0.0F, r * fx, nh * fy, x + w - r, y, z, r, h);
      } else if (w == nw) {
         blitF(g, s, 0.0F, 0.0F, nw * fx, t * fy, x, y, z, w, t);
         tiled(g, s, x, y + t, z, w, h - t - b, 0, t, nw, nh - t - b, nw, nh);
         blitF(g, s, 0.0F, (nh - b) * fy, nw * fx, b * fy, x, y + h - b, z, w, b);
      } else {
         blitF(g, s, 0.0F, 0.0F, l * fx, t * fy, x, y, z, l, t);
         blitF(g, s, (nw - r) * fx, 0.0F, r * fx, t * fy, x + w - r, y, z, r, t);
         blitF(g, s, 0.0F, (nh - b) * fy, l * fx, b * fy, x, y + h - b, z, l, b);
         blitF(g, s, (nw - r) * fx, (nh - b) * fy, r * fx, b * fy, x + w - r, y + h - b, z, r, b);
         tiled(g, s, x + l, y, z, w - l - r, t, l, 0, nw - l - r, t, nw, nh);
         tiled(g, s, x + l, y + h - b, z, w - l - r, b, l, nh - b, nw - l - r, b, nw, nh);
         tiled(g, s, x, y + t, z, l, h - t - b, 0, t, l, nh - t - b, nw, nh);
         tiled(g, s, x + w - r, y + t, z, r, h - t - b, nw - r, t, r, nh - t - b, nw, nh);
         tiled(g, s, x + l, y + t, z, w - l - r, h - t - b, l, t, nw - l - r, nh - t - b, nw, nh);
      }
   }

   private GuiSprites() {
   }

   static {
      vanilla();
   }

   public record NineSlice(int width, int height, int left, int top, int right, int bottom) implements GuiSprites.Scaling {
   }

   @FunctionalInterface
   public interface Painter {
      void paint(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6);
   }

   public sealed interface Scaling permits GuiSprites.Stretch, GuiSprites.Tile, GuiSprites.NineSlice {
   }

   public record Sprite(ResourceLocation texture, int u, int v, int width, int height, int textureWidth, int textureHeight, GuiSprites.Scaling scaling) {
   }

   public record Stretch() implements GuiSprites.Scaling {
   }

   public record Tile(int width, int height) implements GuiSprites.Scaling {
   }
}
