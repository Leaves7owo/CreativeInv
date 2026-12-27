package dev.timeyea.creativeinv.menu.client.creative;

import org.jetbrains.annotations.Nullable;

/**
 * Pure text-field state for the group editor: text, cursor and selection anchor. Indices are
 * UTF-16 offsets kept on code-point boundaries so surrogate pairs are never split in half. No
 * rendering or Minecraft types are involved, which keeps the editing rules directly testable.
 */
final class GroupNameField {
   static final int MAX_LENGTH = 64;

   private String text;
   private int cursor;
   private int anchor;

   GroupNameField(@Nullable String initial) {
      this.text = trimToLength(initial == null ? "" : initial);
      this.cursor = this.text.length();
      this.anchor = this.cursor;
   }

   String text() {
      return this.text;
   }

   int cursor() {
      return this.cursor;
   }

   int selectionStart() {
      return Math.min(this.anchor, this.cursor);
   }

   int selectionEnd() {
      return Math.max(this.anchor, this.cursor);
   }

   boolean hasSelection() {
      return this.anchor != this.cursor;
   }

   String selectedText() {
      return this.text.substring(this.selectionStart(), this.selectionEnd());
   }

   void setValue(@Nullable String value) {
      this.text = trimToLength(value == null ? "" : value);
      this.cursor = this.text.length();
      this.anchor = this.cursor;
   }

   void setCursor(int index) {
      int pos = this.boundary(index);
      this.cursor = pos;
      this.anchor = pos;
   }

   void setSelection(int anchor, int cursor) {
      this.anchor = this.boundary(anchor);
      this.cursor = this.boundary(cursor);
   }

   void selectAll() {
      this.anchor = 0;
      this.cursor = this.text.length();
   }

   private void moveTo(int position, boolean extendSelection) {
      int pos = this.boundary(position);
      this.cursor = pos;
      if (!extendSelection) {
         this.anchor = pos;
      }
   }

   void moveLeft(boolean extendSelection) {
      if (!extendSelection && this.hasSelection()) {
         this.moveTo(this.selectionStart(), false);
         return;
      }
      int prev = this.previous(this.cursor);
      this.moveTo(prev, extendSelection);
   }

   void moveRight(boolean extendSelection) {
      if (!extendSelection && this.hasSelection()) {
         this.moveTo(this.selectionEnd(), false);
         return;
      }
      int next = this.next(this.cursor);
      this.moveTo(next, extendSelection);
   }

   void home(boolean extendSelection) {
      this.moveTo(0, extendSelection);
   }

   void end(boolean extendSelection) {
      this.moveTo(this.text.length(), extendSelection);
   }

   /** Inserts {@code value} (already filtered by the caller) at the cursor/selection. */
   boolean insert(@Nullable String value, int maxLength) {
      if (value == null || value.isEmpty()) {
         return false;
      }
      String removed = this.deleteSelectionInternal();
      int room = Math.max(0, maxLength - this.text.codePointCount(0, this.text.length()));
      if (room == 0) {
         return removed != null;
      }
      StringBuilder added = new StringBuilder();
      int used = 0;
      for (int i = 0; i < value.length(); ) {
         int cp = value.codePointAt(i);
         int step = Character.charCount(cp);
         if (used >= room) {
            break;
         }
         added.appendCodePoint(cp);
         used++;
         i += step;
      }
      if (added.length() == 0) {
         return removed != null;
      }
      int at = this.cursor;
      this.text = this.text.substring(0, at) + added + this.text.substring(at);
      this.cursor = at + added.length();
      this.anchor = this.cursor;
      return true;
   }

   boolean backspace() {
      if (this.hasSelection()) {
         return this.deleteSelectionInternal() != null;
      }
      if (this.cursor == 0) {
         return false;
      }
      int prev = this.previous(this.cursor);
      this.text = this.text.substring(0, prev) + this.text.substring(this.cursor);
      this.cursor = prev;
      this.anchor = prev;
      return true;
   }

   boolean deleteForward() {
      if (this.hasSelection()) {
         return this.deleteSelectionInternal() != null;
      }
      if (this.cursor >= this.text.length()) {
         return false;
      }
      int next = this.next(this.cursor);
      this.text = this.text.substring(0, this.cursor) + this.text.substring(next);
      this.anchor = this.cursor;
      return true;
   }

   @Nullable
   String deleteSelection() {
      return this.deleteSelectionInternal();
   }

   @Nullable
   private String deleteSelectionInternal() {
      if (!this.hasSelection()) {
         return null;
      }
      int start = this.selectionStart();
      int end = this.selectionEnd();
      String removed = this.text.substring(start, end);
      this.text = this.text.substring(0, start) + this.text.substring(end);
      this.cursor = start;
      this.anchor = start;
      return removed;
   }

   private int boundary(int index) {
      int pos = Math.max(0, Math.min(this.text.length(), index));
      if (pos > 0 && pos < this.text.length() && Character.isLowSurrogate(this.text.charAt(pos))
            && Character.isHighSurrogate(this.text.charAt(pos - 1))) {
         pos--;
      }
      return pos;
   }

   private int previous(int index) {
      if (index <= 0) {
         return 0;
      }
      int prev = index - 1;
      if (prev > 0 && Character.isLowSurrogate(this.text.charAt(prev))
            && Character.isHighSurrogate(this.text.charAt(prev - 1))) {
         prev--;
      }
      return prev;
   }

   private int next(int index) {
      if (index >= this.text.length()) {
         return this.text.length();
      }
      int next = index + 1;
      if (next < this.text.length() && Character.isHighSurrogate(this.text.charAt(index))
            && Character.isLowSurrogate(this.text.charAt(next))) {
         next++;
      }
      return next;
   }

   private static String trimToLength(String value) {
      if (value.codePointCount(0, value.length()) <= MAX_LENGTH) {
         return value;
      }
      int end = value.offsetByCodePoints(0, MAX_LENGTH);
      return value.substring(0, end);
   }
}
