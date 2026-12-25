package dev.timeyea.creativeinv.core.port.vertex;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import org.jetbrains.annotations.Nullable;

public class BufferBuilder extends Vertices.Writer {
   private final com.mojang.blaze3d.vertex.BufferBuilder vanilla;
   private boolean built;

   public BufferBuilder(ByteBufferBuilder memory, Mode mode, VertexFormat format) {
      this(memory.vanilla(), mode, format);
   }

   BufferBuilder(com.mojang.blaze3d.vertex.BufferBuilder vanilla, Mode mode, VertexFormat format) {
      super(vanilla, Vertices.mask(format), format);
      this.vanilla = vanilla;
      if (vanilla.building()) {
         discard(vanilla);
      }

      vanilla.begin(mode, format);
   }

   @Nullable
   public MeshData build() {
      if (this.built) {
         throw new IllegalStateException("BufferBuilder was already built");
      }

      this.built = true;
      this.flush();
      RenderedBuffer rendered = this.vanilla.endOrDiscardIfEmpty();
      return rendered == null ? null : new MeshData(rendered);
   }

   public MeshData buildOrThrow() {
      MeshData mesh = this.build();
      if (mesh == null) {
         throw new IllegalStateException("BufferBuilder was empty");
      } else {
         return mesh;
      }
   }

   public com.mojang.blaze3d.vertex.BufferBuilder vanilla() {
      this.flush();
      return this.vanilla;
   }

   static void discard(com.mojang.blaze3d.vertex.BufferBuilder vanilla) {
      RenderedBuffer rendered = vanilla.endOrDiscardIfEmpty();
      if (rendered != null) {
         rendered.release();
      }
   }
}
