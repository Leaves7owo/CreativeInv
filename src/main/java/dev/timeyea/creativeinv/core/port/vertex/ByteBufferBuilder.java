package dev.timeyea.creativeinv.core.port.vertex;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

public class ByteBufferBuilder implements AutoCloseable {
   private static final Map<Integer, ArrayDeque<com.mojang.blaze3d.vertex.BufferBuilder>> POOL = new HashMap<>();
   private final int sizeClass;
   private com.mojang.blaze3d.vertex.BufferBuilder vanilla;

   public ByteBufferBuilder(int capacity) {
      int size = 4096;

      while (size < capacity && size < 1073741824) {
         size <<= 1;
      }

      this.sizeClass = size;
      com.mojang.blaze3d.vertex.BufferBuilder pooled;
      synchronized (POOL) {
         ArrayDeque<com.mojang.blaze3d.vertex.BufferBuilder> free = POOL.get(size);
         pooled = free == null ? null : free.pollFirst();
      }

      this.vanilla = pooled != null ? pooled : new com.mojang.blaze3d.vertex.BufferBuilder(Math.max(256, size / 6));
   }

   com.mojang.blaze3d.vertex.BufferBuilder vanilla() {
      if (this.vanilla == null) {
         throw new IllegalStateException("ByteBufferBuilder is closed");
      } else {
         return this.vanilla;
      }
   }

   public void clear() {
      this.discard();
   }

   public void discard() {
      if (this.vanilla != null) {
         if (this.vanilla.building()) {
            BufferBuilder.discard(this.vanilla);
         }

         this.vanilla.discard();
      }
   }

   @Override
   public void close() {
      if (this.vanilla != null) {
         this.discard();
         synchronized (POOL) {
            POOL.computeIfAbsent(this.sizeClass, k -> new ArrayDeque<>()).addFirst(this.vanilla);
         }

         this.vanilla = null;
      }
   }
}
