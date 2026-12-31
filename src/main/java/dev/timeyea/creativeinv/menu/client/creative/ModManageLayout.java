package dev.timeyea.creativeinv.menu.client.creative;

/** Pure frame and row-stack geometry for the mod-management panel. */
final class ModManageLayout {
   record Frame(int x, int y, int w, int h, int searchX, int searchY, int searchW, int searchH,
         int toolbarY, int listTop, int listBottom, int footerY) {
   }

   private ModManageLayout() {
   }

   static Frame frame(int screenWidth, int screenHeight) {
      int w = Math.min(360, Math.max(140, screenWidth - 24));
      int h = Math.min(380, Math.max(140, screenHeight - 24));
      int x = (screenWidth - w) / 2;
      int y = (screenHeight - h) / 2;
      int searchX = x + 10;
      int searchY = y + 28;
      int searchW = w - 20;
      int searchH = 18;
      int toolbarY = searchY + searchH + 6;
      int listTop = toolbarY + 16 + 5;
      int footerY = y + h - 22;
      int listBottom = footerY - 2;
      return new Frame(x, y, w, h, searchX, searchY, searchW, searchH, toolbarY, listTop, listBottom, footerY);
   }

   static int viewHeight(int listTop, int listBottom) {
      return Math.max(0, listBottom - listTop);
   }

   /** Cumulative row tops; the returned array has {@code heights.length + 1} entries. */
   static int[] rowTops(int[] heights) {
      int[] tops = new int[heights.length + 1];
      for (int i = 0; i < heights.length; i++) {
         tops[i + 1] = tops[i] + Math.max(0, heights[i]);
      }
      return tops;
   }

   static int contentHeight(int[] tops) {
      return tops.length == 0 ? 0 : tops[tops.length - 1];
   }

   static int rowTop(int[] tops, int index) {
      if (tops.length == 0) {
         return 0;
      }
      int at = Math.max(0, Math.min(index, tops.length - 1));
      return tops[at];
   }

   static int rowIndexAt(int listTop, int listBottom, int scroll, int[] tops, double mouseY) {
      if (tops.length <= 1 || mouseY < listTop || mouseY >= listBottom) {
         return -1;
      }
      int rel = (int)(mouseY - listTop) + scroll;
      for (int i = 0; i < tops.length - 1; i++) {
         if (rel >= tops[i] && rel < tops[i + 1]) {
            return i;
         }
      }
      return -1;
   }

   static int rowScreenY(int listTop, int scroll, int rowTop) {
      return listTop - scroll + rowTop;
   }

   static int clampInt(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   static int lineY(int listTop, int listBottom, int scroll, int contentY) {
      if (listBottom - listTop <= 0) {
         return listTop;
      }
      return clampInt(listTop - scroll + contentY, listTop, listBottom - 1);
   }

   static int clampContentLine(int contentY, int contentHeight) {
      return clampInt(contentY, 0, contentHeight);
   }
}
