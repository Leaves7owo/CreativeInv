package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroupHeaderLayoutTest {
   @Test
   void labelMustFitTheCaptionRoom() {
      assertTrue(GroupHeaderLayout.fits(48, 48));
      assertTrue(GroupHeaderLayout.fits(0, 0));
      assertFalse(GroupHeaderLayout.fits(49, 48));
   }

   @Test
   void ruleStartsAfterTheGapAndKeepsTheAvailableLength() {
      assertEquals(54, GroupHeaderLayout.ruleStart(10, 40));
      assertEquals(46, GroupHeaderLayout.ruleLength(10, 40, 100));
      assertTrue(GroupHeaderLayout.ruleFits(10, 40, 100));
      assertEquals(8, GroupHeaderLayout.ruleY(0));
      assertEquals(18, GroupHeaderLayout.ruleY(10));
   }

   @Test
   void longLabelsLeaveNoRoomForARule() {
      // Sidebar: textX=4, sideW=100 => captionRoom=92, rightEdge=96.
      // A 92px label exactly fills the room, leaving no hairline.
      assertTrue(GroupHeaderLayout.fits(92, 92));
      assertFalse(GroupHeaderLayout.ruleFits(4, 92, 96));
      assertEquals(0, GroupHeaderLayout.ruleLength(4, 92, 96));

      // Seven pixels of leftover space is below the minimum hairline length.
      assertFalse(GroupHeaderLayout.ruleFits(4, 81, 96));
      assertEquals(7, GroupHeaderLayout.ruleLength(4, 81, 96));
      assertTrue(GroupHeaderLayout.ruleFits(4, 80, 96));
   }

   @Test
   void firstGroupNeverGetsARule() {
      assertFalse(GroupHeaderLayout.shouldDrawRule(true, true, 4, 40, 96));
      assertTrue(GroupHeaderLayout.shouldDrawRule(false, true, 4, 40, 96));
      assertFalse(GroupHeaderLayout.shouldDrawRule(false, false, 4, 40, 96));
   }
}
