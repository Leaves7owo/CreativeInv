package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModTabOriginTest {
   @Test
   void defaultGroupsMarkTabsWhoseHomeIsElsewhere() {
      assertTrue(ModTabOrigin.movedIn(false, "rojiura", "mcwdoors"));
      assertTrue(ModTabOrigin.movedIn(false, ModGroupDef.UNGROUPED_ID, "rojiura"));
   }

   @Test
   void defaultGroupsDoNotMarkTheirOwnTabs() {
      assertFalse(ModTabOrigin.movedIn(false, "rojiura", "rojiura"));
      assertFalse(ModTabOrigin.movedIn(false, ModGroupDef.UNGROUPED_ID, ModGroupDef.UNGROUPED_ID));
   }

   @Test
   void unknownHomeIsNeverMarked() {
      assertFalse(ModTabOrigin.movedIn(false, "rojiura", null));
      assertFalse(ModTabOrigin.movedIn(false, ModGroupDef.UNGROUPED_ID, null));
   }

   @Test
   void customGroupsHaveNoNativeTabsSoTheyNeverMark() {
      assertFalse(ModTabOrigin.movedIn(true, "custom:test", "rojiura"));
      assertFalse(ModTabOrigin.movedIn(true, "custom:test", ModGroupDef.UNGROUPED_ID));
      assertFalse(ModTabOrigin.movedIn(true, "custom:test", null));
   }
}
