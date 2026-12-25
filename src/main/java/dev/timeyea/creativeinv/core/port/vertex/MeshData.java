package dev.timeyea.creativeinv.core.port.vertex;

import com.mojang.blaze3d.vertex.BufferBuilder.DrawState;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import java.nio.ByteBuffer;

public class MeshData implements AutoCloseable {
   private final RenderedBuffer rendered;
   private boolean handedOver;

   MeshData(RenderedBuffer rendered) {
      this.rendered = rendered;
   }

   public ByteBuffer vertexBuffer() {
      return this.rendered.vertexBuffer();
   }

   public ByteBuffer indexBuffer() {
      return this.rendered.indexBuffer();
   }

   public DrawState drawState() {
      return this.rendered.drawState();
   }

   public RenderedBuffer rendered() {
      this.handedOver = true;
      return this.rendered;
   }

   @Override
   public void close() {
      if (!this.handedOver) {
         this.handedOver = true;
         this.rendered.release();
      }
   }
}
