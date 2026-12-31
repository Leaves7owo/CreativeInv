package dev.timeyea.creativeinv.menu.client.creative;

import org.jetbrains.annotations.Nullable;

/** Pure geometry for the group editor popup. */
final class GroupEditorLayout {
   private static final int FIELD_X = 10;
   private static final int FIELD_H = 18;
   private static final int FOOTER_Y_OFFSET = 2;
   private static final int FOOTER_BUTTON_H = 16;
   private static final int ROW_H = 18;
   private static final int ROW_REMOVE_W = 14;
   private static final int ROW_REMOVE_H = 14;

   record Frame(int x, int y, int w, int h, int fieldY, int footerY, int rowX, int rowW) {
   }

   private GroupEditorLayout() {
   }

   static Frame frame(int screenWidth, int screenHeight) {
      int w = Math.min(300, Math.max(200, screenWidth - 24));
      int h = Math.min(250, Math.max(190, screenHeight - 24));
      int x = (screenWidth - w) / 2;
      int y = (screenHeight - h) / 2;
      return new Frame(x, y, w, h, y + 36, y + h - 24, x + 6, w - 12);
   }

   static int closeX(Frame frame) {
      return frame.x + frame.w - 18;
   }

   static int hintY(Frame frame) {
      return frame.fieldY + 21;
   }

   static int membersTitleY(Frame frame, boolean showsDefaultHint) {
      return frame.y + (showsDefaultHint ? 74 : 62);
   }

   static int membersTop(Frame frame, boolean showsDefaultHint) {
      return membersTitleY(frame, showsDefaultHint) + 12;
   }

   static int fieldLeft(Frame frame) {
      return frame.x + FIELD_X;
   }

   static int fieldWidth(Frame frame, @Nullable Rect restore) {
      int right = restore == null ? frame.x + frame.w - FIELD_X : restore.x() - 4;
      return Math.max(30, right - fieldLeft(frame));
   }

   static @Nullable Rect restoreRect(Frame frame, boolean showsDefaultHint, boolean nameDiffers, int width) {
      if (!showsDefaultHint || !nameDiffers) {
         return null;
      }
      return new Rect(frame.x + frame.w - FIELD_X - width, frame.fieldY, width, FIELD_H);
   }

   static Rect footerButton(Frame frame, int buttonWidth) {
      return new Rect(frame.x + FIELD_X, frame.footerY + FOOTER_Y_OFFSET, buttonWidth, FOOTER_BUTTON_H);
   }

   static Rect footerButtonRight(Frame frame, int buttonWidth) {
      return new Rect(frame.x + frame.w - FIELD_X - buttonWidth, frame.footerY + FOOTER_Y_OFFSET,
            buttonWidth, FOOTER_BUTTON_H);
   }

   static @Nullable Rect resetTabsRect(Frame frame, Rect delete, Rect done, int naturalWidth) {
      int left = delete.x() + delete.w() + 4;
      int width = Math.min(naturalWidth, Math.max(0, done.x() - 4 - left));
      return new Rect(left, frame.footerY + FOOTER_Y_OFFSET, width, FOOTER_BUTTON_H);
   }

   static Rect memberRow(Frame frame, int y) {
      return new Rect(frame.rowX, y, frame.rowW, ROW_H);
   }

   static Rect memberRemove(Frame frame, int y) {
      return new Rect(frame.x + frame.w - 20, y + 2, ROW_REMOVE_W, ROW_REMOVE_H);
   }

   static int visibleMemberRows(Frame frame, boolean showsDefaultHint) {
      return Math.max(1, (frame.footerY - 4 - membersTop(frame, showsDefaultHint)) / ROW_H);
   }

   static int maxScroll(int memberCount, int visibleRows) {
      return Math.max(0, memberCount - visibleRows);
   }

   static int memberViewHeight(int visibleRows) {
      return visibleRows * ROW_H;
   }

   static int memberScrollCenterX(Frame frame) {
      return frame.x + frame.w - 4;
   }
}
