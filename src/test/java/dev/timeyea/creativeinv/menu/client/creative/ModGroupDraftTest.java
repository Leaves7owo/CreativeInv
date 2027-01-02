package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModGroupDraftTest {
   private static ModGroupDraft draft() {
      return new ModGroupDraft(
            List.of(
                  new ModGroupDef("create", null, List.of("create:main", "create:logistics")),
                  new ModGroupDef("custom:tools", "Tools", List.of("minecraft:tools"))),
            List.of("create:logistics", "create:main", "minecraft:tools"),
            List.of("custom:tools", "create"));
   }

   @Test
   void freshDraftIsCleanAndCannotUndo() {
      ModGroupDraft draft = draft();
      assertFalse(draft.dirty());
      assertFalse(draft.canUndo());
      assertFalse(draft.undo());

      assertEquals(List.of("create:main", "create:logistics"), draft.find("create").tabs());
      assertEquals(List.of("custom:tools", "create"), draft.modOrder());
      assertEquals(List.of("create:logistics", "create:main", "minecraft:tools"), draft.tabOrder());
   }

   @Test
   void createRenameAndDeleteStayInDraftAndUndoRestores() {
      ModGroupDraft draft = draft();
      String key = draft.createGroup("New Group", List.of("create:main"));
      assertNotNull(draft.find(key));
      assertEquals(List.of("create:logistics"), draft.find("create").tabs());
      assertEquals(key, draft.defs().get(2).id());
      assertTrue(draft.dirty());
      assertTrue(draft.canUndo());

      assertTrue(draft.rename(key, "Renamed"));
      assertEquals("Renamed", draft.find(key).name());

      assertTrue(draft.deleteGroup("custom:tools"));
      assertNull(draft.find("custom:tools"));

      assertTrue(draft.undo());
      assertNotNull(draft.find("custom:tools"));
      assertTrue(draft.undo());
      assertEquals("New Group", draft.find(key).name());
      assertTrue(draft.undo());
      assertNull(draft.find(key));
      assertFalse(draft.dirty());
   }

   @Test
   void revertNameRemovesOverrideWithoutTouchingCustomGroups() {
      ModGroupDraft draft = new ModGroupDraft(
            List.of(
                  new ModGroupDef("create", "Create Mod", List.of("create:main")),
                  new ModGroupDef("custom:c", "C", List.of())),
            List.of(), List.of());
      assertTrue(draft.revertName("create"));
      assertNull(draft.find("create").name());
      assertTrue(draft.undo());
      assertEquals("Create Mod", draft.find("create").name());
      assertFalse(draft.revertName("custom:c"));
   }

   @Test
   void moveTabsIntoAnotherGroupUpdatesBothDefinitions() {
      ModGroupDraft draft = draft();
      assertTrue(draft.moveTabs(List.of("create:main"), "custom:tools", "minecraft:tools", false,
            List.of("minecraft:tools")));
      assertEquals(List.of("create:logistics"), draft.find("create").tabs());
      assertEquals(List.of("create:main", "minecraft:tools"), draft.find("custom:tools").tabs());

      assertTrue(draft.undo());
      assertEquals(List.of("create:main", "create:logistics"), draft.find("create").tabs());
      assertEquals(List.of("minecraft:tools"), draft.find("custom:tools").tabs());
   }

   @Test
   void removeAndResetGroupTabsGoThroughResetPlan() {
      ModGroupDraft draft = new ModGroupDraft(
            List.of(new ModGroupDef("create", null, List.of("create:main", "other:tab"))),
            List.of("other:tab", "create:main"),
            List.of());
      assertTrue(draft.removeTab("create", "other:tab"));
      assertEquals(List.of("create:main"), draft.find("create").tabs());
      assertTrue(draft.undo());

      List<String> registry = List.of("create:main", "other:tab");
      assertTrue(draft.canResetGroupTabs("create", List.of("create:main", "other:tab"), registry));
      assertTrue(draft.resetGroupTabs("create", List.of("create:main", "other:tab"), registry));
      assertEquals(List.of("create:main", "other:tab"), draft.find("create").tabs());
      assertEquals(List.of(), draft.tabOrder());
      assertTrue(draft.undo());
   }

   @Test
   void forkIsIndependentAndAdoptMergesAsOneUndoStep() {
      ModGroupDraft parent = draft();
      ModGroupDraft fork = parent.fork();
      assertFalse(fork.dirty());
      assertFalse(fork.canUndo());

      String key = fork.createGroup("New Group", List.of("create:main"));
      assertNotNull(fork.find(key));
      assertTrue(fork.rename("custom:tools", "Renamed"));
      assertTrue(fork.resetModOrder());
      assertTrue(fork.dirty());

      // The parent is untouched until the fork is adopted.
      assertFalse(parent.dirty());
      assertFalse(parent.canUndo());
      assertTrue(parent.find(key) == null);
      assertEquals("Tools", parent.find("custom:tools").name());
      assertEquals(List.of("custom:tools", "create"), parent.modOrder());

      assertTrue(parent.adopt(fork));
      assertTrue(parent.dirty());
      assertNotNull(parent.find(key));
      assertEquals("Renamed", parent.find("custom:tools").name());
      assertEquals(List.of(), parent.modOrder());

      // One undo reverts everything the fork did.
      assertTrue(parent.undo());
      assertFalse(parent.dirty());
      assertNull(parent.find(key));
      assertEquals("Tools", parent.find("custom:tools").name());
      assertEquals(List.of("custom:tools", "create"), parent.modOrder());
   }

   @Test
   void adoptWithoutChangesReturnsFalseAndDiscardedForkLeavesParentClean() {
      ModGroupDraft parent = draft();
      assertFalse(parent.adopt(parent.fork()));

      ModGroupDraft fork = parent.fork();
      fork.createGroup("Ghost", List.of());
      // Simulates closing the editor without clicking Done.
      assertFalse(parent.dirty());
      assertTrue(parent.defs().stream().noneMatch(def -> "Ghost".equals(def.name())));
      assertEquals(2, parent.defs().size());
   }

   @Test
   void orderChangesAreNormalizedAndTracked() {
      ModGroupDraft draft = draft();
      assertFalse(draft.setModOrder(List.of("custom:tools", "create")));
      assertTrue(draft.setModOrder(List.of("create", "custom:tools", "create")));
      assertEquals(List.of("create", "custom:tools"), draft.modOrder());
      assertTrue(draft.resetModOrder());
      assertEquals(List.of(), draft.modOrder());
      assertTrue(draft.undo());
      assertEquals(List.of("create", "custom:tools"), draft.modOrder());

      assertTrue(draft.setTabOrder(List.of("minecraft:tools")));
      assertEquals(List.of("minecraft:tools"), draft.tabOrder());
   }
}
