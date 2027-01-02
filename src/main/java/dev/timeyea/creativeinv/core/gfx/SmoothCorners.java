package dev.timeyea.creativeinv.core.gfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.port.vertex.BufferBuilder;
import dev.timeyea.creativeinv.core.port.vertex.BufferUploader;
import dev.timeyea.creativeinv.core.port.vertex.MeshData;
import dev.timeyea.creativeinv.core.port.vertex.Tesselator;
import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

public final class SmoothCorners {
   private static final int SAMPLES = 16;
   private static final int MAX_RADIUS = 64;
    private static final int MAX_SCALE = 32;
    private static final SmoothCorners.Mask[][] MASKS = new SmoothCorners.Mask[SmoothCorners.Kind.values().length][2145];
   private static boolean failed;
   private static volatile boolean pendingReset;
   private static long drawCount;

   public static boolean active() {
      return !failed && Theme.current().smoothCorners();
   }

   /** Builds the corner masks the first frame is likely to use (panel radius and 2 px buttons). */
   public static void prewarm() {
      if (!active()) {
         return;
      }
      int radius = Math.max(1, Theme.current().radius());
      for (int r : radius == 2 ? new int[]{2} : new int[]{radius, 2}) {
         mask(SmoothCorners.Kind.FILL, r);
         mask(SmoothCorners.Kind.RING, r);
         mask(SmoothCorners.Kind.SHADOW, r);
      }
   }

   public static boolean circles() {
      return active() && !Theme.current().isVanilla();
   }

   public static int scale() {
      return Math.max(1, Math.min(32, (int)Math.round(Minecraft.getInstance().getWindow().getGuiScale())));
   }

   private static int slot(int r, int s) {
      return r * 33 + s;
   }

   public static float inset(int r, int row) {
      double dy = r - (row + 0.5);
      return (float)(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy)));
   }

   static boolean fill(GuiGraphics g, int x, int y, int w, int h, int color, int r) {
      SmoothCorners.Mask m = mask(SmoothCorners.Kind.FILL, r);
      if (m == null) {
         return false;
      }

      BufferBuilder b = begin(g, m);
      Matrix4f pose = g.pose().last().pose();
      corners(b, pose, m, x, y, w, h, r, color);
      solid(b, pose, m, x + r, y, w - 2 * r, r, color);
      solid(b, pose, m, x, y + r, w, h - 2 * r, color);
      solid(b, pose, m, x + r, y + h - r, w - 2 * r, r, color);
      end(b);
      return true;
   }

   static boolean outline(GuiGraphics g, int x, int y, int w, int h, int color, int r) {
      SmoothCorners.Mask m = mask(SmoothCorners.Kind.RING, r);
      if (m == null) {
         return false;
      }

      BufferBuilder b = begin(g, m);
      Matrix4f pose = g.pose().last().pose();
      corners(b, pose, m, x, y, w, h, r, color);
      solid(b, pose, m, x + r, y, w - 2 * r, 1, color);
      solid(b, pose, m, x + r, y + h - 1, w - 2 * r, 1, color);
      solid(b, pose, m, x, y + r, 1, h - 2 * r, color);
      solid(b, pose, m, x + w - 1, y + r, 1, h - 2 * r, color);
      end(b);
      return true;
   }

   static boolean shadow(GuiGraphics g, int x, int y, int w, int h, int color, int r) {
      if (w >= 2 * r + 2 && h >= 2 * r + 2) {
         SmoothCorners.Mask m = mask(SmoothCorners.Kind.SHADOW, r);
         if (m == null) {
            return false;
         }

         BufferBuilder b = begin(g, m);
         Matrix4f pose = g.pose().last().pose();
         piece(b, pose, m, 0, x + w - r, y + 2, r + 2, r, false, false, color);
         solid(b, pose, m, x + w, y + 2 + r, 2, h - 2 * r - 2, color);
         piece(b, pose, m, 1, x + w - r, y + h - r, r + 2, r + 2, false, false, color);
         solid(b, pose, m, x + 2 + r, y + h, w - 2 * r - 2, 2, color);
         piece(b, pose, m, 2, x + 2, y + h - r, r, r + 2, false, false, color);
         end(b);
         return true;
      } else {
         return false;
      }
   }

   static boolean disc(GuiGraphics g, int cx, int cy, int r, int color) {
      return round(g, SmoothCorners.Kind.DISC, cx, cy, r, color);
   }

   static boolean ring(GuiGraphics g, int cx, int cy, int r, int color) {
      return round(g, SmoothCorners.Kind.HOOP, cx, cy, r, color);
   }

   private static boolean round(GuiGraphics g, SmoothCorners.Kind kind, int cx, int cy, int r, int color) {
      SmoothCorners.Mask m = mask(kind, r);
      if (m == null) {
         return false;
      }

      BufferBuilder b = begin(g, m);
      piece(b, g.pose().last().pose(), m, 0, cx - r, cy - r, 2 * r + 1, 2 * r + 1, false, false, color);
      end(b);
      return true;
   }

   private static void corners(BufferBuilder b, Matrix4f pose, SmoothCorners.Mask m, int x, int y, int w, int h, int r, int color) {
      piece(b, pose, m, 0, x, y, r, r, false, false, color);
      piece(b, pose, m, 0, x + w - r, y, r, r, true, false, color);
      piece(b, pose, m, 0, x, y + h - r, r, r, false, true, color);
      piece(b, pose, m, 0, x + w - r, y + h - r, r, r, true, true, color);
   }

   private static void piece(
      BufferBuilder b, Matrix4f pose, SmoothCorners.Mask m, int piece, int x, int y, int w, int h, boolean mirrorX, boolean mirrorY, int color
   ) {
      if (w > 0 && h > 0) {
         float u0 = m.u(piece, 0.0F);
         float u1 = m.u(piece, m.w[piece]);
         float v0 = m.v(0.0F);
         float v1 = m.v(m.h[piece]);
         float ul = mirrorX ? u1 : u0;
         float ur = mirrorX ? u0 : u1;
         float vt = mirrorY ? v1 : v0;
         float vb = mirrorY ? v0 : v1;
         b.addVertex(pose, x, y, 0.0F).setUv(ul, vt).setColor(color);
         b.addVertex(pose, x, y + h, 0.0F).setUv(ul, vb).setColor(color);
         b.addVertex(pose, x + w, y + h, 0.0F).setUv(ur, vb).setColor(color);
         b.addVertex(pose, x + w, y, 0.0F).setUv(ur, vt).setColor(color);
      }
   }

   private static void solid(BufferBuilder b, Matrix4f pose, SmoothCorners.Mask m, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) {
         float u = m.solidU();
         float v = m.solidV();
         b.addVertex(pose, x, y, 0.0F).setUv(u, v).setColor(color);
         b.addVertex(pose, x, y + h, 0.0F).setUv(u, v).setColor(color);
         b.addVertex(pose, x + w, y + h, 0.0F).setUv(u, v).setColor(color);
         b.addVertex(pose, x + w, y, 0.0F).setUv(u, v).setColor(color);
      }
   }

   private static BufferBuilder begin(GuiGraphics g, SmoothCorners.Mask m) {
      g.flush();
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, m.texture());
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
      return Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private static void end(BufferBuilder b) {
      MeshData mesh = b.build();
      if (mesh != null) {
         drawCount++;
         BufferUploader.drawWithShader(mesh);
      }
   }

   /** Monotonic count of submitted rounded-shape draws, for the opt-in perf log. */
   public static long drawCount() {
      return drawCount;
   }

    private static SmoothCorners.Mask mask(SmoothCorners.Kind kind, int r) {
       drainReset();
       if (r >= 1 && r <= 64) {
         int s = scale();
         SmoothCorners.Mask[] made = MASKS[kind.ordinal()];
         SmoothCorners.Mask m = made[slot(r, s)];
         if (m != null) {
            return m;
         }

         try {
            m = make(pieces(kind, r, s));
         } catch (RuntimeException e) {
            failed = true;
            ModContext.LOGGER.warn("[CreativeInv] smooth corners are off for this session (the pixel steps stand in): {}", e.toString());
            return null;
         }

         made[slot(r, s)] = m;
         return m;
      } else {
         return null;
      }
   }

   private static SmoothCorners.Piece[] pieces(SmoothCorners.Kind kind, int r, int t) {
      int R = r * t;
      double rr = (double)R * R;

      return switch (kind) {
         case FILL -> new SmoothCorners.Piece[]{new SmoothCorners.Piece(R, R, (px, py) -> inCorner(px, py, R, R, rr))};
         case RING -> {
            double ri = R - t;
            yield new SmoothCorners.Piece[]{
               new SmoothCorners.Piece(
                  R,
                  R,
                  (px, py) -> inCorner(px, py, R, R, rr)
                     && (!(px >= t) || !(py >= t) || !(px >= R) && !(py >= R) && (!(ri > 0.0) || !(sq(R - px) + sq(R - py) <= ri * ri)))
               )
            };
         }
         case SHADOW -> {
            int d = 2 * t;
            yield new SmoothCorners.Piece[]{new SmoothCorners.Piece(R + d, R, (px, py) -> {
               boolean inS = px <= R + d && py >= 0.0 && (px <= d || py >= R || sq(px - d) + sq(py - R) <= rr);
               boolean inP = px <= R && py >= -d && (px <= 0.0 || py >= R - d || sq(px) + sq(py - (R - d)) <= rr);
               return inS && !inP;
            }), new SmoothCorners.Piece(R + d, R + d, (px, py) -> {
               boolean inS = px <= R + d && py <= R + d && (px <= d || py <= d || sq(px - d) + sq(py - d) <= rr);
               boolean inP = px <= R && py <= R && (px <= 0.0 || py <= 0.0 || sq(px) + sq(py) <= rr);
               return inS && !inP;
            }), new SmoothCorners.Piece(R, R + d, (px, py) -> {
               boolean inS = px >= 0.0 && py <= R + d && (px >= R || py <= d || sq(px - R) + sq(py - d) <= rr);
               boolean inP = py <= R && px >= -d && (px >= R - d || py <= 0.0 || sq(px - (R - d)) + sq(py) <= rr);
               return inS && !inP;
            })};
         }
         case DISC, HOOP -> {
            int D = (2 * r + 1) * t;
            double c = D / 2.0;
            double outer = (r + 0.5) * t;
            double inner = (r - 0.5) * t;
            boolean hoop = kind == SmoothCorners.Kind.HOOP;
            yield new SmoothCorners.Piece[]{new SmoothCorners.Piece(D, D, (px, py) -> {
               double d2 = sq(px - c) + sq(py - c);
               return d2 <= outer * outer && (!hoop || d2 >= inner * inner);
            })};
         }
      };
   }

   private static boolean inCorner(double px, double py, double cx, double cy, double rr) {
      return px >= cx || py >= cy || sq(cx - px) + sq(cy - py) <= rr;
   }

   private static double sq(double v) {
      return v * v;
   }

   private static SmoothCorners.Mask make(SmoothCorners.Piece[] pieces) {
      int width = 3;
      int height = 1;

      for (int i = 0; i < pieces.length; i++) {
         width += pieces[i].w() + (i > 0 ? 2 : 0);
         height = Math.max(height, pieces[i].h());
      }

      int[] at = new int[pieces.length];
      int[] pw = new int[pieces.length];
      int[] ph = new int[pieces.length];
      NativeImage image = new NativeImage(width, height, true);
      int x = 0;

      for (int i = 0; i < pieces.length; i++) {
         SmoothCorners.Piece p = pieces[i];
         if (i > 0) {
            x += 2;
         }

         at[i] = x;
         pw[i] = p.w();
         ph[i] = p.h();

         for (int py = 0; py < height; py++) {
            int row = Math.min(py, p.h() - 1);

            for (int px = 0; px < p.w(); px++) {
               image.setPixelRGBA(x + px, py, white(coverage(p.shape(), px, row)));
            }

            image.setPixelRGBA(x + p.w(), py, image.getPixelRGBA(x + p.w() - 1, py));
            if (i > 0) {
               image.setPixelRGBA(x - 1, py, image.getPixelRGBA(x, py));
            }
         }

         x += p.w();
      }

      for (int py = 0; py < height; py++) {
         image.setPixelRGBA(width - 2, py, white(1.0F));
         image.setPixelRGBA(width - 1, py, white(1.0F));
      }

      int texture = TextureUtil.generateTextureId();
      TextureUtil.prepareImage(texture, width, height);
      RenderSystem.bindTexture(texture);
      image.upload(0, 0, 0, 0, 0, width, height, true, true, false, true);
      return new SmoothCorners.Mask(texture, width, height, at, pw, ph);
   }

   private static float coverage(SmoothCorners.Shape shape, int px, int py) {
      int in = 0;

      for (int sy = 0; sy < 16; sy++) {
         double y = py + (sy + 0.5) / 16.0;

         for (int sx = 0; sx < 16; sx++) {
            if (shape.inside(px + (sx + 0.5) / 16.0, y)) {
               in++;
            }
         }
      }

      return in / 256.0F;
   }

   private static int white(float alpha) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24 | 16777215;
   }

    public static void release() {
       for (SmoothCorners.Mask[] kind : MASKS) {
         for (int i = 0; i < kind.length; i++) {
            if (kind[i] != null) {
               TextureUtil.releaseTextureId(kind[i].texture());
            }

            kind[i] = null;
          }
       }
    }

    /**
     * Drops cached masks and clears the failure latch so corner drawing can retry.
     * Safe to call from any thread; the GL work is deferred to the render thread.
     */
    public static void reset() {
       failed = false;
       if (RenderSystem.isOnRenderThread()) {
          pendingReset = false;
          release();
       } else {
          pendingReset = true;
       }
    }

    private static void drainReset() {
       if (pendingReset && RenderSystem.isOnRenderThread()) {
          pendingReset = false;
          release();
       }
    }

   private SmoothCorners() {
   }

   private enum Kind {
      FILL,
      RING,
      SHADOW,
      DISC,
      HOOP;
   }

   private record Mask(int texture, int width, int height, int[] at, int[] w, int[] h) {
      float u(int piece, float px) {
         return (this.at[piece] + px) / this.width;
      }

      float v(float py) {
         return py / this.height;
      }

      float solidU() {
         return (this.width - 1.0F) / this.width;
      }

      float solidV() {
         return 0.5F / this.height;
      }
   }

   private record Piece(int w, int h, SmoothCorners.Shape shape) {
   }

   @FunctionalInterface
   private interface Shape {
      boolean inside(double var1, double var3);
   }
}
