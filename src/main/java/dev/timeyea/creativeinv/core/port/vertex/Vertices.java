package dev.timeyea.creativeinv.core.port.vertex;

import com.google.common.collect.UnmodifiableIterator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

public final class Vertices {
   static final int POSITION = 1;
   static final int COLOR = 2;
   static final int UV0 = 4;
   static final int UV1 = 8;
   static final int UV2 = 16;
   static final int NORMAL = 32;

   public static VertexConsumer getBuffer(MultiBufferSource source, RenderType type) {
      return of(source.getBuffer(type), type.format());
   }

   public static VertexConsumer of(com.mojang.blaze3d.vertex.VertexConsumer sink, VertexFormat format) {
      return sink instanceof VertexConsumer already ? already : new Vertices.Writer(sink, mask(format), format);
   }

   public static VertexConsumer of(com.mojang.blaze3d.vertex.VertexConsumer sink) {
      return sink instanceof VertexConsumer already ? already : new Vertices.Writer(sink, 0);
   }

   static int mask(VertexFormat format) {
      int mask = 0;
      UnmodifiableIterator var2 = format.getElements().iterator();

      while (var2.hasNext()) {
         VertexFormatElement e = (VertexFormatElement)var2.next();
         switch (e.getUsage()) {
            case POSITION:
               mask |= 1;
               break;
            case COLOR:
               mask |= 2;
               break;
            case NORMAL:
               mask |= 32;
               break;
            case UV:
               mask |= e.getIndex() == 0 ? 4 : (e.getIndex() == 1 ? 8 : (e.getIndex() == 2 ? 16 : 0));
         }
      }

      return mask;
   }

   private Vertices() {
   }

   static class Writer implements VertexConsumer {
      protected final com.mojang.blaze3d.vertex.VertexConsumer out;
      private final int required;
      @Nullable
      private final VertexFormat format;
      private int have;
      private float x;
      private float y;
      private float z;
      private float u;
      private float v;
      private float nx;
      private float ny;
      private float nz;
      private int red;
      private int green;
      private int blue;
      private int alpha;
      private int overlayU;
      private int overlayV;
      private int lightU;
      private int lightV;

      Writer(com.mojang.blaze3d.vertex.VertexConsumer out, int required) {
         this(out, required, null);
      }

      Writer(com.mojang.blaze3d.vertex.VertexConsumer out, int required, @Nullable VertexFormat format) {
         this.out = out;
         this.required = required;
         this.format = format;
      }

      private VertexConsumer got(int attribute) {
         this.have |= attribute;
         if (this.required != 0 && (this.have & this.required) == this.required) {
            this.flush();
         }

         return this;
      }

      @Override
      public void flush() {
         int h = this.have;
         this.have = 0;
         if ((h & 1) != 0) {
            if (this.format != null) {
               this.writeInFormatOrder(h);
            } else {
               int write = this.required == 0 ? h : h & this.required;
               this.out.vertex(this.x, this.y, this.z);
               if ((write & 2) != 0) {
                  this.out.color(this.red, this.green, this.blue, this.alpha);
               }

               if ((write & 4) != 0) {
                  this.out.uv(this.u, this.v);
               }

               if ((write & 8) != 0) {
                  this.out.overlayCoords(this.overlayU, this.overlayV);
               }

               if ((write & 16) != 0) {
                  this.out.uv2(this.lightU, this.lightV);
               }

               if ((write & 32) != 0) {
                  this.out.normal(this.nx, this.ny, this.nz);
               }

               this.out.endVertex();
            }
         }
      }

      private void writeInFormatOrder(int h) {
         UnmodifiableIterator var2 = this.format.getElements().iterator();

         while (var2.hasNext()) {
            VertexFormatElement e = (VertexFormatElement)var2.next();
            switch (e.getUsage()) {
               case POSITION:
                  this.out.vertex(this.x, this.y, this.z);
                  break;
               case COLOR:
                  if ((h & 2) != 0) {
                     this.out.color(this.red, this.green, this.blue, this.alpha);
                  } else {
                     this.out.color(0, 0, 0, 0);
                  }
                  break;
               case NORMAL:
                  if ((h & 32) != 0) {
                     this.out.normal(this.nx, this.ny, this.nz);
                  } else {
                     this.out.normal(0.0F, 0.0F, 0.0F);
                  }
                  break;
               case UV:
                  switch (e.getIndex()) {
                     case 0:
                        if ((h & 4) != 0) {
                           this.out.uv(this.u, this.v);
                        } else {
                           this.out.uv(0.0F, 0.0F);
                        }
                        break;
                     case 1:
                        if ((h & 8) != 0) {
                           this.out.overlayCoords(this.overlayU, this.overlayV);
                        } else {
                           this.out.overlayCoords(0, 0);
                        }
                        break;
                     case 2:
                        if ((h & 16) != 0) {
                           this.out.uv2(this.lightU, this.lightV);
                        } else {
                           this.out.uv2(0, 0);
                        }
                  }
            }
         }

         this.out.endVertex();
      }

      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.flush();
         this.x = x;
         this.y = y;
         this.z = z;
         return this.got(1);
      }

      @Override
      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         this.red = red;
         this.green = green;
         this.blue = blue;
         this.alpha = alpha;
         return this.got(2);
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         this.u = u;
         this.v = v;
         return this.got(4);
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         this.overlayU = u;
         this.overlayV = v;
         return this.got(8);
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         this.lightU = u;
         this.lightV = v;
         return this.got(16);
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         this.nx = x;
         this.ny = y;
         this.nz = z;
         return this.got(32);
      }

      @Override
      public void defaultColor(int red, int green, int blue, int alpha) {
         this.out.defaultColor(red, green, blue, alpha);
      }

      @Override
      public void unsetDefaultColor() {
         this.out.unsetDefaultColor();
      }
   }
}
