package dev.timeyea.creativeinv.menu.client.creative;

import java.util.Objects;

/** Screen-space rectangle used by the popup panels. */
final class Rect {
   final int x;
   final int y;
   final int w;
   final int h;

   Rect(int x, int y, int w, int h) {
      this.x = x;
      this.y = y;
      this.w = w;
      this.h = h;
   }

   int x() {
      return this.x;
   }

   int y() {
      return this.y;
   }

   int w() {
      return this.w;
   }

   int h() {
      return this.h;
   }

   boolean hit(double mx, double my) {
      return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (!(other instanceof Rect rect)) {
         return false;
      }
      return this.x == rect.x && this.y == rect.y && this.w == rect.w && this.h == rect.h;
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.x, this.y, this.w, this.h);
   }

   @Override
   public String toString() {
      return "Rect[x=" + this.x + ", y=" + this.y + ", w=" + this.w + ", h=" + this.h + "]";
   }
}
