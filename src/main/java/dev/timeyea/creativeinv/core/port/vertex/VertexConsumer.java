package dev.timeyea.creativeinv.core.port.vertex;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Vec3i;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public interface VertexConsumer extends com.mojang.blaze3d.vertex.VertexConsumer {
   VertexConsumer addVertex(float var1, float var2, float var3);

   VertexConsumer setColor(int var1, int var2, int var3, int var4);

   VertexConsumer setUv(float var1, float var2);

   VertexConsumer setUv1(int var1, int var2);

   VertexConsumer setUv2(int var1, int var2);

   VertexConsumer setNormal(float var1, float var2, float var3);

   default void flush() {
   }

   default com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) {
      return this.addVertex((float)x, (float)y, (float)z);
   }

   default com.mojang.blaze3d.vertex.VertexConsumer color(int red, int green, int blue, int alpha) {
      return this.setColor(red, green, blue, alpha);
   }

   default com.mojang.blaze3d.vertex.VertexConsumer uv(float u, float v) {
      return this.setUv(u, v);
   }

   default com.mojang.blaze3d.vertex.VertexConsumer overlayCoords(int u, int v) {
      return this.setUv1(u, v);
   }

   default com.mojang.blaze3d.vertex.VertexConsumer uv2(int u, int v) {
      return this.setUv2(u, v);
   }

   default com.mojang.blaze3d.vertex.VertexConsumer normal(float x, float y, float z) {
      return this.setNormal(x, y, z);
   }

   default void endVertex() {
      this.flush();
   }

   default void defaultColor(int red, int green, int blue, int alpha) {
   }

   default void unsetDefaultColor() {
   }

   default void addVertex(float x, float y, float z, int color, float u, float v, int packedOverlay, int packedLight, float nx, float ny, float nz) {
      this.addVertex(x, y, z);
      this.setColor(color);
      this.setUv(u, v);
      this.setOverlay(packedOverlay);
      this.setLight(packedLight);
      this.setNormal(nx, ny, nz);
   }

   default VertexConsumer setColor(float red, float green, float blue, float alpha) {
      return this.setColor((int)(red * 255.0F), (int)(green * 255.0F), (int)(blue * 255.0F), (int)(alpha * 255.0F));
   }

   default VertexConsumer setColor(int argb) {
      return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
   }

   default VertexConsumer setWhiteAlpha(int alpha) {
      return this.setColor(255, 255, 255, alpha);
   }

   default VertexConsumer setLight(int packedLight) {
      return this.setUv2(packedLight & 65535, packedLight >> 16 & 65535);
   }

   default VertexConsumer setOverlay(int packedOverlay) {
      return this.setUv1(packedOverlay & 65535, packedOverlay >> 16 & 65535);
   }

   default VertexConsumer addVertex(Vector3f pos) {
      return this.addVertex(pos.x(), pos.y(), pos.z());
   }

   default VertexConsumer addVertex(Pose pose, Vector3f pos) {
      return this.addVertex(pose, pos.x(), pos.y(), pos.z());
   }

   default VertexConsumer addVertex(Pose pose, float x, float y, float z) {
      return this.addVertex(pose.pose(), x, y, z);
   }

   default VertexConsumer addVertex(Matrix4f pose, float x, float y, float z) {
      Vector3f p = pose.transformPosition(x, y, z, new Vector3f());
      return this.addVertex(p.x(), p.y(), p.z());
   }

   default VertexConsumer setNormal(Pose pose, float x, float y, float z) {
      Vector3f n = pose.normal().transform(new Vector3f(x, y, z));
      return this.setNormal(n.x(), n.y(), n.z());
   }

   default void putBulkData(Pose pose, BakedQuad quad, float red, float green, float blue, float alpha, int packedLight, int packedOverlay) {
      this.flush();
      int[] data = quad.getVertices();
      Vec3i face = quad.getDirection().getNormal();
      Matrix4f matrix = pose.pose();
      Vector3f normal = pose.normal().transform(new Vector3f(face.getX(), face.getY(), face.getZ()));
      int vertices = data.length / 8;
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer bytes = stack.malloc(DefaultVertexFormat.BLOCK.getVertexSize());
         IntBuffer ints = bytes.asIntBuffer();

         for (int i = 0; i < vertices; i++) {
            ints.clear();
            ints.put(data, i * 8, 8);
            Vector4f p = matrix.transform(new Vector4f(bytes.getFloat(0), bytes.getFloat(4), bytes.getFloat(8), 1.0F));
            this.vertex(
               p.x(),
               p.y(),
               p.z(),
               red,
               green,
               blue,
               alpha,
               bytes.getFloat(16),
               bytes.getFloat(20),
               packedOverlay,
               packedLight,
               normal.x(),
               normal.y(),
               normal.z()
            );
         }
      } catch (Throwable var20) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var19) {
               var20.addSuppressed(var19);
            }
         }

         throw var20;
      }

      if (stack != null) {
         stack.close();
      }
   }
}
