package dev.timeyea.creativeinv.core.port.vertex;

public final class BufferUploader {
   public static void drawWithShader(MeshData mesh) {
      com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh.rendered());
   }

   public static void draw(MeshData mesh) {
      com.mojang.blaze3d.vertex.BufferUploader.draw(mesh.rendered());
   }

   public static void reset() {
      com.mojang.blaze3d.vertex.BufferUploader.reset();
   }

   public static void invalidate() {
      com.mojang.blaze3d.vertex.BufferUploader.invalidate();
   }

   private BufferUploader() {
   }
}
