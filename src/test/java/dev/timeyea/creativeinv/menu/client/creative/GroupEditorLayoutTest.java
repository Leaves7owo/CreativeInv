package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class GroupEditorLayoutTest {
   @Test
   void frameSizesAndCentersWithinBounds() {
      GroupEditorLayout.Frame large = GroupEditorLayout.frame(800, 600);
      assertEquals(new GroupEditorLayout.Frame(250, 175, 300, 250, 211, 401, 256, 288), large);

      GroupEditorLayout.Frame medium = GroupEditorLayout.frame(220, 220);
      assertEquals(new GroupEditorLayout.Frame(10, 12, 200, 196, 48, 184, 16, 188), medium);

      GroupEditorLayout.Frame tiny = GroupEditorLayout.frame(200, 160);
      assertEquals(new GroupEditorLayout.Frame(0, -15, 200, 190, 21, 151, 6, 188), tiny);
   }

   @Test
   void headerAndMembersFollowHintMode() {
      GroupEditorLayout.Frame frame = GroupEditorLayout.frame(800, 600);
      assertEquals(532, GroupEditorLayout.closeX(frame));
      assertEquals(232, GroupEditorLayout.hintY(frame));
      assertEquals(249, GroupEditorLayout.membersTitleY(frame, true));
      assertEquals(261, GroupEditorLayout.membersTop(frame, true));
      assertEquals(237, GroupEditorLayout.membersTitleY(frame, false));
      assertEquals(249, GroupEditorLayout.membersTop(frame, false));

      assertEquals(7, GroupEditorLayout.visibleMemberRows(frame, true));
      assertEquals(8, GroupEditorLayout.visibleMemberRows(frame, false));
      assertEquals(3, GroupEditorLayout.maxScroll(10, 7));
      assertEquals(0, GroupEditorLayout.maxScroll(3, 7));
      assertEquals(126, GroupEditorLayout.memberViewHeight(7));
      assertEquals(546, GroupEditorLayout.memberScrollCenterX(frame));
   }

   @Test
   void nameFieldShrinksForRestoreAndFooterDoesNotOverlapDone() {
      GroupEditorLayout.Frame frame = GroupEditorLayout.frame(800, 600);
      assertEquals(260, GroupEditorLayout.fieldLeft(frame));
      assertEquals(280, GroupEditorLayout.fieldWidth(frame, null));

      Rect restore = GroupEditorLayout.restoreRect(frame, true, true, 80);
      assertEquals(new Rect(460, 211, 80, 18), restore);
      assertEquals(196, GroupEditorLayout.fieldWidth(frame, restore));
      assertNull(GroupEditorLayout.restoreRect(frame, false, true, 80));
      assertNull(GroupEditorLayout.restoreRect(frame, true, false, 80));

      Rect delete = GroupEditorLayout.footerButton(frame, 50);
      Rect done = GroupEditorLayout.footerButtonRight(frame, 60);
      assertEquals(new Rect(260, 403, 50, 16), delete);
      assertEquals(new Rect(480, 403, 60, 16), done);
      assertEquals(new Rect(314, 403, 100, 16), GroupEditorLayout.resetTabsRect(frame, delete, done, 100));
      assertEquals(new Rect(314, 403, 162, 16), GroupEditorLayout.resetTabsRect(frame, delete, done, 200));
   }

   @Test
   void memberRowsReserveSpaceForRemoveButton() {
      GroupEditorLayout.Frame frame = GroupEditorLayout.frame(800, 600);
      assertEquals(new Rect(256, 10, 288, 18), GroupEditorLayout.memberRow(frame, 10));
      assertEquals(new Rect(530, 12, 14, 14), GroupEditorLayout.memberRemove(frame, 10));
   }
}
