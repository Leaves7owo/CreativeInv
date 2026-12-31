package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TextCursorsTest {
   @Test
   void movesAcrossCodePointsWithoutSplittingSurrogates() {
      String text = "a\uD83D\uDE00b";
      assertEquals(3, TextCursors.nextIndex(text, 1));
      assertEquals(4, TextCursors.nextIndex(text, 3));
      assertEquals(4, TextCursors.nextIndex(text, 4));
      assertEquals(1, TextCursors.previousIndex(text, 3));
      assertEquals(3, TextCursors.previousIndex(text, 4));
      assertEquals(0, TextCursors.previousIndex(text, 0));
   }

   @Test
   void boundariesClampToTextLength() {
      assertEquals(0, TextCursors.previousIndex("ab", -3));
      assertEquals(2, TextCursors.nextIndex("ab", 99));
      assertEquals(2, TextCursors.nextIndex("ab", 2));
      assertEquals(1, TextCursors.previousIndex("ab", 99));
      assertEquals(0, TextCursors.previousIndex("ab", 1));
   }

   @Test
   void filtersClipboardByCodePointWithoutBreakingAstralCharacters() {
      String value = "a\uD83D\uDE00bx";
      assertEquals("b", TextCursors.filterCodePoints(value, cp -> cp == 'b'));
      assertEquals("\uD83D\uDE00", TextCursors.filterCodePoints(value, cp -> cp == 0x1F600));
      assertEquals("abx", TextCursors.filterCodePoints(value, cp -> cp <= Character.MAX_VALUE && Character.isLetter((char)cp)));
   }
}
