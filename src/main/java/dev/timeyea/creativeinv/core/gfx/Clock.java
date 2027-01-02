package dev.timeyea.creativeinv.core.gfx;

public final class Clock {
   public static long nowMs() {
      return System.nanoTime() / 1000000L;
   }

   public static long nowNanos() {
      return System.nanoTime();
   }

   private Clock() {
   }
}
