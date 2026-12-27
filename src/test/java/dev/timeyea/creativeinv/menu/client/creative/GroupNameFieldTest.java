package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroupNameFieldTest {
   @Test
   void startsWithCursorAtTheEndAndSupportsSelection() {
      GroupNameField field = new GroupNameField("Macaw's Mods");
      assertEquals("Macaw's Mods", field.text());
      assertEquals(field.text().length(), field.cursor());
      assertFalse(field.hasSelection());

      field.setSelection(2, 6);
      assertTrue(field.hasSelection());
      assertEquals("caw'", field.selectedText());
      assertEquals(2, field.selectionStart());
      assertEquals(6, field.selectionEnd());

      field.selectAll();
      assertEquals("Macaw's Mods", field.selectedText());
   }

   @Test
   void arrowsCollapseSelectionsAndExtendWhenShiftIsHeld() {
      GroupNameField field = new GroupNameField("abc");
      field.setSelection(1, 3);
      field.moveLeft(false);
      assertEquals(1, field.cursor());
      assertFalse(field.hasSelection());
      field.moveRight(false);
      assertEquals(2, field.cursor());

      field.setCursor(1);
      field.home(true);
      assertTrue(field.hasSelection());
      assertEquals(0, field.selectionStart());
      assertEquals(1, field.selectionEnd());
      field.end(false);
      assertEquals(3, field.cursor());
      assertFalse(field.hasSelection());
   }

   @Test
   void surrogatePairsAreNeverSplitAndCountAsOneCharacter() {
      GroupNameField field = new GroupNameField("a\uD83D\uDE00b");
      field.setCursor(2);
      assertEquals(1, field.cursor());
      field.moveRight(false);
      assertEquals(3, field.cursor());
      field.moveLeft(false);
      assertEquals(1, field.cursor());
      field.setSelection(1, 3);
      assertEquals("\uD83D\uDE00", field.selectedText());
      assertEquals("\uD83D\uDE00", field.deleteSelection());
      assertEquals("ab", field.text());
      assertEquals(1, field.cursor());

      field.setCursor(1);
      assertTrue(field.backspace());
      assertEquals("b", field.text());
      assertFalse(field.backspace());
      assertTrue(field.deleteForward());
      assertEquals("", field.text());
      field.insert("\uD83D\uDE00", 1);
      assertEquals("\uD83D\uDE00", field.text());
      field.setCursor(0);
      assertFalse(field.backspace());
      assertTrue(field.deleteForward());
      assertEquals("", field.text());
   }

   @Test
   void insertReplacesSelectionAndHonorsTheCodePointLimit() {
      GroupNameField field = new GroupNameField("abc");
      assertTrue(field.insert("def", 5));
      assertEquals("abcde", field.text());
      assertEquals(5, field.cursor());
      assertFalse(field.insert("x", 5));

      field.selectAll();
      assertTrue(field.insert("xy", 5));
      assertEquals("xy", field.text());

      field.selectAll();
      assertTrue(field.insert("\uD83D\uDE00\uD83D\uDE00\uD83D\uDE00", 2));
      assertEquals("\uD83D\uDE00\uD83D\uDE00", field.text());
      assertEquals(4, field.cursor());
   }

   @Test
   void setValueTruncatesToMaximumLength() {
      String longName = "a".repeat(GroupNameField.MAX_LENGTH + 5);
      GroupNameField field = new GroupNameField(longName);
      assertEquals(GroupNameField.MAX_LENGTH, field.text().length());
      field.setValue("ok");
      assertEquals("ok", field.text());
      assertEquals(2, field.cursor());
      assertFalse(field.hasSelection());
      field.setValue(null);
      assertEquals("", field.text());
   }
}
