package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModGroupDefsTest {
   @Test
   void customGroupsGetStableUniqueSlugsAndTakeTheirTabs() {
      List<ModGroupDef> defs = ModGroupDefs.createGroup(
            List.of(), "Macaw's Mods", List.of("mcwdoors:main", "mcwfences:main"));
      assertEquals("custom:macaws-mods", defs.get(0).id());
      assertEquals("Macaw's Mods", defs.get(0).name());
      assertEquals(List.of("mcwdoors:main", "mcwfences:main"), defs.get(0).tabs());

      defs = ModGroupDefs.createGroup(defs, "Macaw's Mods", List.of("mcwdoors:main"));
      assertEquals("custom:macaws-mods-2", defs.get(1).id());
      assertEquals(List.of("mcwfences:main"), defs.get(0).tabs());

      List<ModGroupDef> chinese = ModGroupDefs.createGroup(List.of(), "森罗厨房", List.of());
      assertEquals("custom:group", chinese.get(0).id());
      assertEquals("森罗厨房", chinese.get(0).name());
      assertTrue(chinese.get(0).tabs().isEmpty());
   }

   @Test
   void createGroupPullsTabsOutOfNamespaceAndCustomDefinitions() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("create", null, List.of("create:main", "mcwdoors:main")),
            new ModGroupDef("custom:old", "Old", List.of("create:logistics")));
      List<ModGroupDef> next = ModGroupDefs.createGroup(
            base, "New", List.of("mcwdoors:main", "create:logistics"));
      assertEquals(List.of("create:main"), ModGroupDefs.find(next, "create").tabs());
      assertEquals(List.of(), ModGroupDefs.find(next, "custom:old").tabs());
      assertEquals(List.of("mcwdoors:main", "create:logistics"), next.get(2).tabs());
   }

   @Test
   void normalizeDeduplicatesIdsAndTabsAndKeepsEmptyCustomGroups() {
      List<ModGroupDef> defs = ModGroupDefs.normalize(List.of(
            new ModGroupDef("custom:a", "A", List.of("x:one", "x:one", "y:two")),
            new ModGroupDef("custom:a", "Duplicate", List.of("z:three")),
            new ModGroupDef("create", null, List.of("x:one")),
            new ModGroupDef("mcwdoors", null, List.of()),
            new ModGroupDef("custom:empty", null, List.of())));
      assertEquals(2, defs.size());
      assertEquals(List.of("x:one", "y:two"), defs.get(0).tabs());
      assertEquals("custom:empty", defs.get(1).id());
      assertEquals(List.of(), defs.get(1).tabs());
   }

   @Test
   void renameChangesCustomAndDefaultGroupsAndCreatesNameOverrides() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:create", "Create", List.of("create:main")),
            new ModGroupDef("create", null, List.of("create:logistics")));
      List<ModGroupDef> renamed = ModGroupDefs.rename(base, "custom:create", "  Create 全家桶  ");
      assertEquals("Create 全家桶", ModGroupDefs.find(renamed, "custom:create").name());
      assertNull(ModGroupDefs.find(ModGroupDefs.rename(base, "custom:create", "  "), "custom:create").name());

      List<ModGroupDef> namespace = ModGroupDefs.rename(base, "create", "Create Logistics");
      assertEquals("Create Logistics", ModGroupDefs.find(namespace, "create").name());
      assertEquals(List.of("create:logistics"), ModGroupDefs.find(namespace, "create").tabs());

      List<ModGroupDef> bucket = ModGroupDefs.rename(base, ModGroupDef.UNGROUPED_ID, "Misc");
      ModGroupDef misc = ModGroupDefs.find(bucket, ModGroupDef.UNGROUPED_ID);
      assertNotNull(misc);
      assertEquals("Misc", misc.name());
      assertTrue(misc.tabs().isEmpty());

      List<ModGroupDef> created = ModGroupDefs.rename(base, "mcwdoors", "Doors");
      assertEquals("Doors", ModGroupDefs.find(created, "mcwdoors").name());
      assertTrue(ModGroupDefs.find(created, "mcwdoors").tabs().isEmpty());
      assertEquals(base, ModGroupDefs.rename(base, "custom:missing", "Nope"));
   }

   @Test
   void normalizeKeepsNamedEmptyDefaultGroupOverrides() {
      List<ModGroupDef> defs = ModGroupDefs.normalize(List.of(
            new ModGroupDef("create", "Mechanical", List.of()),
            new ModGroupDef("mcwdoors", null, List.of())));
      assertEquals(1, defs.size());
      assertEquals("create", defs.get(0).id());
      assertEquals("Mechanical", defs.get(0).name());
      assertTrue(defs.get(0).tabs().isEmpty());
   }

   @Test
   void defaultGroupOperationsKeepANameOverride() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:holder", "Holder", List.of("foreign:tab")),
            new ModGroupDef("create", "Mechanical", List.of("create:main")));
      List<ModGroupDef> moved = ModGroupDefs.moveTabs(
            base, List.of("create:main"), "custom:holder", null, true, null);
      ModGroupDef create = ModGroupDefs.find(moved, "create");
      assertNotNull(create);
      assertEquals("Mechanical", create.name());
      assertTrue(create.tabs().isEmpty());
      assertTrue(ModGroupDefs.createGroup(moved, "New", List.of("foreign:tab")).stream()
            .anyMatch(def -> def.id().equals("create") && "Mechanical".equals(def.name())));
   }

   @Test
   void resetGroupReturnsTabsHomeButKeepsANameOverride() {
      List<ModGroupDef> named = ModGroupDefs.resetGroup(
            List.of(new ModGroupDef("create", "Mechanical", List.of("create:main", "foreign:tab"))),
            "create");
      ModGroupDef create = ModGroupDefs.find(named, "create");
      assertNotNull(create);
      assertEquals("Mechanical", create.name());
      assertTrue(create.tabs().isEmpty());

      assertTrue(ModGroupDefs.resetGroup(
            List.of(new ModGroupDef("create", null, List.of("create:main"))), "create").isEmpty());
      List<ModGroupDef> custom = List.of(
            new ModGroupDef("custom:holder", "Holder", List.of("foreign:tab")));
      assertEquals(custom, ModGroupDefs.resetGroup(custom, "custom:holder"));
      assertEquals(List.of(), ModGroupDefs.resetGroup(List.of(), "create"));
   }

   @Test
   void revertNameDropsOnlyTheDefaultGroupsNameOverride() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("create", "Mechanical", List.of("create:main", "foreign:tab")),
            new ModGroupDef("mcwdoors", "Doors", List.of()),
            new ModGroupDef("custom:holder", "Holder", List.of("foreign:other")));

      List<ModGroupDef> reverted = ModGroupDefs.revertName(base, "create");
      ModGroupDef create = ModGroupDefs.find(reverted, "create");
      assertNotNull(create);
      assertNull(create.name());
      assertEquals(List.of("create:main", "foreign:tab"), create.tabs());

      assertNull(ModGroupDefs.find(ModGroupDefs.revertName(base, "mcwdoors"), "mcwdoors"));
      assertEquals(base, ModGroupDefs.revertName(base, "custom:holder"));
      assertEquals(base, ModGroupDefs.revertName(base, "not_installed"));
      assertEquals(reverted, ModGroupDefs.revertName(reverted, "create"));
   }

   @Test
   void deleteGroupDropsOnlyTheDefinition() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:macaw", "Macaw", List.of("mcwdoors:main")),
            new ModGroupDef("custom:other", "Other", List.of("create:main")));
      List<ModGroupDef> deleted = ModGroupDefs.deleteGroup(base, "custom:macaw");
      assertEquals(1, deleted.size());
      assertEquals("custom:other", deleted.get(0).id());
      assertEquals(base, ModGroupDefs.deleteGroup(base, "custom:missing"));
      assertEquals(List.of(), ModGroupDefs.deleteGroup(List.of(new ModGroupDef("create", null, List.of("create:main"))), "create"));
   }

   @Test
   void removeTabKeepsEmptyCustomGroupsButDropsEmptyNamespaceGroups() {
      List<ModGroupDef> custom = ModGroupDefs.removeTab(
            List.of(new ModGroupDef("custom:macaw", "Macaw", List.of("mcwdoors:main"))),
            "custom:macaw", "mcwdoors:main");
      assertEquals(1, custom.size());
      assertTrue(custom.get(0).tabs().isEmpty());

      List<ModGroupDef> namespace = ModGroupDefs.removeTab(
            List.of(new ModGroupDef("create", null, List.of("mcwdoors:main"))),
            "create", "mcwdoors:main");
      assertTrue(namespace.isEmpty());

      List<ModGroupDef> original = List.of(new ModGroupDef("custom:a", "A", List.of("x:one")));
      assertEquals(original, ModGroupDefs.removeTab(original, "custom:a", "missing:tab"));
      assertEquals(original, ModGroupDefs.removeTab(original, "custom:missing", "x:one"));
   }

   @Test
   void reorderTabMovesInsideAGroupAndReturnsTheOriginalForNoOps() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:a", "A", List.of("x:one", "x:two", "x:three")));
      assertEquals(List.of("x:two", "x:one", "x:three"),
            ModGroupDefs.reorderTab(base, "custom:a", "x:two", "x:one").get(0).tabs());
      assertEquals(List.of("x:one", "x:three", "x:two"),
            ModGroupDefs.reorderTab(base, "custom:a", "x:two", null).get(0).tabs());
      assertEquals(List.of("x:two", "x:three", "x:one"),
            ModGroupDefs.reorderTab(base, "custom:a", "x:one", null).get(0).tabs());
      assertEquals(base, ModGroupDefs.reorderTab(base, "custom:a", "x:one", "x:two"));
      assertEquals(base, ModGroupDefs.reorderTab(base, "custom:a", "missing:tab", "x:one"));
      assertEquals(base, ModGroupDefs.reorderTab(base, "custom:missing", "x:one", null));
   }

   @Test
   void moveTabsMaterializesANamespaceGroupFromItsCurrentTabs() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:holder", "Holder", List.of("foreign:tab")));
      List<ModGroupDef> next = ModGroupDefs.moveTabs(
            base, List.of("foreign:tab"), "minecraft", "minecraft:building", true,
            List.of("minecraft:building", "minecraft:decorations"));
      ModGroupDef moved = ModGroupDefs.find(next, "minecraft");
      assertNotNull(moved);
      assertFalse(moved.custom());
      assertEquals(List.of("minecraft:building", "foreign:tab", "minecraft:decorations"), moved.tabs());
      assertEquals(List.of(), ModGroupDefs.find(next, "custom:holder").tabs());
   }

   @Test
   void moveTabsKeepsBlockOrderAndSupportsStartEndAndTargetTab() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:a", "A", List.of("x:one", "x:two", "x:three")),
            new ModGroupDef("custom:b", "B", List.of("y:one")));
      List<ModGroupDef> front = ModGroupDefs.moveTabs(
            base, List.of("x:three", "x:one"), "custom:b", null, false, null);
      assertEquals(List.of("x:three", "x:one", "y:one"), ModGroupDefs.find(front, "custom:b").tabs());
      assertEquals(List.of("x:two"), ModGroupDefs.find(front, "custom:a").tabs());

      List<ModGroupDef> end = ModGroupDefs.moveTabs(
            base, List.of("x:one"), "custom:b", null, true, null);
      assertEquals(List.of("y:one", "x:one"), ModGroupDefs.find(end, "custom:b").tabs());

      List<ModGroupDef> after = ModGroupDefs.moveTabs(
            base, List.of("x:one"), "custom:a", "x:two", true, null);
      assertEquals(List.of("x:two", "x:one", "x:three"), ModGroupDefs.find(after, "custom:a").tabs());
   }

   @Test
   void moveTabsRejectsMissingCustomTargetsAndTargetsInsideTheMovingBlock() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:a", "A", List.of("x:one", "x:two")));
      assertEquals(base, ModGroupDefs.moveTabs(base, List.of("x:one"), "custom:missing", null, false, null));
      assertEquals(base, ModGroupDefs.moveTabs(base, List.of("x:one", "x:two"), "custom:a", "x:one", true, null));
      assertEquals(base, ModGroupDefs.moveTabs(base, List.of("x:one"), "custom:a", "missing:tab", true, null));
      assertEquals(base, ModGroupDefs.moveTabs(base, List.of(), "custom:a", null, false, null));
   }

   @Test
   void moveTabsReordersAnUnclaimedTabInAnExplicitNamespaceGroup() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("minecraft", null, List.of("foreign:tab")));
      List<ModGroupDef> next = ModGroupDefs.moveTabs(
            base, List.of("minecraft:decorations"), "minecraft", "minecraft:building", false,
            List.of("foreign:tab", "minecraft:building", "minecraft:decorations"));
      assertEquals(
            List.of("foreign:tab", "minecraft:decorations", "minecraft:building"),
            ModGroupDefs.find(next, "minecraft").tabs());
   }

   @Test
   void aliasesExposeCustomNamesByTabNamespace() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("create", null, List.of("kaleidoscope_extra:food")),
            new ModGroupDef("custom:macaw", "Macaw's Mods", List.of(
                  "mcwdoors:main", "mcwfences:main")),
            new ModGroupDef("custom:unnamed", null, List.of("create:main")));
      Map<String, Set<String>> aliases = ModGroupDefs.aliases(defs);
      assertEquals(Set.of("Macaw's Mods"), aliases.get("mcwdoors"));
      assertEquals(Set.of("Macaw's Mods"), aliases.get("mcwfences"));
      assertFalse(aliases.containsKey("kaleidoscope_extra"));
      assertFalse(aliases.containsKey("create"));
   }

   @Test
   void movingAForeignTabIntoUngroupedMaterializesBucketDefinition() {
      List<ModGroupDef> base = List.of(
            new ModGroupDef("custom:holder", "Holder", List.of("foreign:tab")));
      List<ModGroupDef> next = ModGroupDefs.moveTabs(
            base, List.of("foreign:tab"), ModGroupDef.UNGROUPED_ID, null, true,
            List.of("mcwdoors:main"));
      ModGroupDef bucket = ModGroupDefs.find(next, ModGroupDef.UNGROUPED_ID);
      assertNotNull(bucket);
      assertFalse(bucket.custom());
      assertEquals(List.of("mcwdoors:main", "foreign:tab"), bucket.tabs());
      assertTrue(ModGroupDefs.find(next, "custom:holder").tabs().isEmpty());

      List<ModGroupDef> removed = ModGroupDefs.removeTab(next, ModGroupDef.UNGROUPED_ID, "foreign:tab");
      assertEquals(List.of("mcwdoors:main"), ModGroupDefs.find(removed, ModGroupDef.UNGROUPED_ID).tabs());
      List<ModGroupDef> emptyBucket = ModGroupDefs.removeTab(removed, ModGroupDef.UNGROUPED_ID, "mcwdoors:main");
      assertNull(ModGroupDefs.find(emptyBucket, ModGroupDef.UNGROUPED_ID));
   }
}
