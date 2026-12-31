package dev.timeyea.creativeinv.menu.client.creative;

import java.util.function.IntPredicate;

/** UTF-16 cursor movement helpers that never split a surrogate pair. */
final class TextCursors {
   private TextCursors() {
   }

   static int previousIndex(String text, int index) {
      int at = Math.max(0, Math.min(index, text.length()));
      if (at == 0) {
         return 0;
      }
      int prev = at - 1;
      if (prev > 0 && Character.isLowSurrogate(text.charAt(prev))
            && Character.isHighSurrogate(text.charAt(prev - 1))) {
         prev--;
      }
      return prev;
   }

   static int nextIndex(String text, int index) {
      int at = Math.max(0, Math.min(index, text.length()));
      if (at >= text.length()) {
         return text.length();
      }
      int next = at + 1;
      if (next < text.length() && Character.isHighSurrogate(text.charAt(at))
            && Character.isLowSurrogate(text.charAt(next))) {
         next++;
      }
      return next;
   }

   static String filterCodePoints(String value, IntPredicate allowed) {
      StringBuilder out = new StringBuilder();
      for (int i = 0; i < value.length(); ) {
         int cp = value.codePointAt(i);
         i += Character.charCount(cp);
         if (allowed.test(cp)) {
            out.appendCodePoint(cp);
         }
      }
      return out.toString();
   }
}
