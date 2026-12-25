package dev.timeyea.creativeinv.core.port.vertex;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;

public final class Tesselator {
   private static final Tesselator INSTANCE = new Tesselator();

   public static Tesselator getInstance() {
      return INSTANCE;
   }

   public BufferBuilder begin(Mode mode, VertexFormat format) {
      return new BufferBuilder(com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder(), mode, format);
   }

   public void clear() {
      com.mojang.blaze3d.vertex.BufferBuilder vanilla = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
      if (vanilla.building()) {
         BufferBuilder.discard(vanilla);
      }
   }

   private Tesselator() {
   }
}
