package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreativeEditHistoryTest {
   private static CreativeEditHistory.Snapshot snapshot(String key) {
      return new CreativeEditHistory.Snapshot(
            List.of(new ModGroupDef("custom:" + key, null, List.of())), List.of(), List.of());
   }

   @Test
   void recordsAndUndoesInReverseOrder() {
      CreativeEditHistory history = new CreativeEditHistory();
      history.record(snapshot("a"));
      history.record(snapshot("b"));
      assertEquals(2, history.size());
      assertTrue(history.canUndo());

      assertEquals("custom:b", history.undo().defs().get(0).id());
      assertEquals("custom:a", history.undo().defs().get(0).id());
      assertNull(history.undo());
      assertFalse(history.canUndo());
   }

   @Test
   void keepsOnlyTheMostRecentTwentyEntries() {
      CreativeEditHistory history = new CreativeEditHistory();
      for (int i = 0; i < 25; i++) {
         history.record(snapshot("g" + i));
      }
      assertEquals(CreativeEditHistory.MAX_UNDO, history.size());

      for (int i = 24; i >= 5; i--) {
         assertEquals("custom:g" + i, history.undo().defs().get(0).id());
      }
      assertNull(history.undo());
   }

   @Test
   void snapshotCopiesAndNormalizesItsLists() {
      List<ModGroupDef> defs = new ArrayList<>();
      defs.add(new ModGroupDef("custom:a", null, List.of()));
      List<String> tabOrder = new ArrayList<>(List.of("b", "a", "b", " "));
      List<String> modOrder = new ArrayList<>(List.of("z", "x", "z"));

      CreativeEditHistory.Snapshot snapshot = new CreativeEditHistory.Snapshot(defs, tabOrder, modOrder);
      defs.clear();
      tabOrder.add("later");
      modOrder.clear();

      assertEquals(1, snapshot.defs().size());
      assertEquals(List.of("b", "a"), snapshot.tabOrder());
      assertEquals(List.of("z", "x"), snapshot.modOrder());
   }

   @Test
   void clearDropsAllEntries() {
      CreativeEditHistory history = new CreativeEditHistory();
      history.record(snapshot("a"));
      history.record(snapshot("b"));

      history.clear();

      assertEquals(0, history.size());
      assertFalse(history.canUndo());
      assertNull(history.undo());
   }
}
