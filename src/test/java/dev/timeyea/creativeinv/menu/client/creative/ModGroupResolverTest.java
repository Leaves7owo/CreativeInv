package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModGroupResolverTest {
   private static final List<String> TABS = List.of(
         "minecraft:building_blocks",
         "minecraft:decorations",
         "create:main",
         "create:logistics",
         "kaleidoscope_cookery:main",
         "kaleidoscope_extra:food",
         "mcwdoors:main");

   @Test
   void withoutDefinitionsEveryNamespaceBecomesADefaultGroup() {
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, List.of());
      assertEquals(List.of(
            "minecraft",
            "create",
             ModGroupDef.UNGROUPED_ID), result.ids());
      assertTrue(result.warnings().isEmpty());

      ModGroupResolver.Group create = result.group("create");
      assertNotNull(create);
      assertFalse(create.custom());
      assertFalse(create.explicit());
      assertEquals(List.of("create:main", "create:logistics"), create.tabs());
      assertEquals("create", result.ownerByTabId().get("create:main"));
      assertEquals(ModGroupDef.UNGROUPED_ID, result.ownerByTabId().get("mcwdoors:main"));
      ModGroupResolver.Group ungrouped = result.group(ModGroupDef.UNGROUPED_ID);
      assertNotNull(ungrouped);
      assertEquals(List.of("kaleidoscope_cookery:main", "kaleidoscope_extra:food", "mcwdoors:main"),
            ungrouped.tabs());
      assertEquals(ModGroupDef.UNGROUPED_ID, result.homeOf("mcwdoors:main"));
      assertEquals(ModGroupDef.UNGROUPED_ID, result.homeOf("kaleidoscope_cookery:main"));
      assertEquals("create", result.homeOf("create:main"));
   }

   @Test
   void customGroupClaimsForeignTabsInExplicitOrderAndAppearsAfterDefaults() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("custom:macaw", "Macaw's Mods",
                  List.of("mcwdoors:main", "kaleidoscope_extra:food")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(List.of(
            "minecraft",
            "create",
            "custom:macaw",
            ModGroupDef.UNGROUPED_ID), result.ids());

      ModGroupResolver.Group group = result.group("custom:macaw");
      assertNotNull(group);
      assertTrue(group.custom());
      assertTrue(group.explicit());
      assertEquals("Macaw's Mods", group.name());
      assertEquals(List.of("mcwdoors:main", "kaleidoscope_extra:food"), group.tabs());
      assertEquals("custom:macaw", result.ownerByTabId().get("mcwdoors:main"));
      assertEquals("custom:macaw", result.ownerByTabId().get("kaleidoscope_extra:food"));
      // The single-tab mods were claimed by custom:macaw; only the remaining single-tab mod stays
      // in the ungrouped bucket.
      assertNull(result.group("kaleidoscope_extra"));
      assertEquals(List.of("kaleidoscope_cookery:main"), result.group(ModGroupDef.UNGROUPED_ID).tabs());
   }

   @Test
   void explicitNamespaceGroupCanHostForeignTabsAndAppendsOwnUnclaimedTabs() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("kaleidoscope_cookery", null,
                  List.of("kaleidoscope_extra:food", "kaleidoscope_cookery:main")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      ModGroupResolver.Group group = result.group("kaleidoscope_cookery");
      assertNotNull(group);
      assertFalse(group.custom());
      assertTrue(group.explicit());
      assertEquals(List.of(
            "kaleidoscope_extra:food",
            "kaleidoscope_cookery:main"), group.tabs());
      assertEquals("kaleidoscope_cookery", result.ownerByTabId().get("kaleidoscope_extra:food"));
      assertEquals("kaleidoscope_cookery", result.ownerByTabId().get("kaleidoscope_cookery:main"));
      assertEquals(List.of("minecraft", "create", "kaleidoscope_cookery", ModGroupDef.UNGROUPED_ID), result.ids());
      assertEquals(List.of("mcwdoors:main"), result.group(ModGroupDef.UNGROUPED_ID).tabs());
      assertEquals(ModGroupDef.UNGROUPED_ID, result.homeOf("kaleidoscope_cookery:main"));
   }

   @Test
   void emptyCustomGroupIsKeptBeforeTheTrailingBucketWhileEmptyNamespaceGroupDisappears() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("custom:empty", "Empty", List.of()),
            new ModGroupDef("jei", null, List.of()));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(ModGroupDef.UNGROUPED_ID, result.ids().get(result.ids().size() - 1));
      assertEquals("custom:empty", result.ids().get(result.ids().size() - 2));
      ModGroupResolver.Group empty = result.group("custom:empty");
      assertNotNull(empty);
      assertTrue(empty.tabs().isEmpty());
      assertNull(result.group("jei"));
   }

   @Test
   void unknownTabsAndConflictingOwnershipAreSkippedWithWarnings() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("custom:first", "First", List.of(
                  "mcwdoors:main", "missing:tab", "mcwdoors:main")),
            new ModGroupDef("custom:second", "Second", List.of(
                  "mcwdoors:main", "create:main")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(List.of("mcwdoors:main"), result.group("custom:first").tabs());
      assertEquals(List.of("create:main"), result.group("custom:second").tabs());
      assertEquals("custom:first", result.ownerByTabId().get("mcwdoors:main"));
      assertEquals("custom:second", result.ownerByTabId().get("create:main"));
      assertFalse(result.warnings().isEmpty());
   }

   @Test
   void unknownNamespaceDefinitionIsDroppedButCustomDefinitionWithUnknownNameIsKept() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("not_installed", null, List.of("mcwdoors:main")),
            new ModGroupDef("custom:host", "Host", List.of("jei:main")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(ModGroupDef.UNGROUPED_ID, result.ownerByTabId().get("mcwdoors:main"));
      assertEquals(List.of(), result.group("custom:host").tabs());
      assertEquals(List.of("minecraft", "create", "custom:host", ModGroupDef.UNGROUPED_ID),
            result.ids());
      assertFalse(result.warnings().isEmpty());
   }

   @Test
   void explicitUngroupedDefinitionCanAcceptForeignTabsAndStillStaysLast() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef(ModGroupDef.UNGROUPED_ID, null, List.of("create:main")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(List.of("minecraft", "create", ModGroupDef.UNGROUPED_ID), result.ids());

      ModGroupResolver.Group create = result.group("create");
      assertNotNull(create);
      assertEquals(List.of("create:logistics"), create.tabs());
      assertEquals("create", result.ownerByTabId().get("create:logistics"));
      assertEquals("create", result.homeOf("create:main"));

      ModGroupResolver.Group bucket = result.group(ModGroupDef.UNGROUPED_ID);
      assertEquals(List.of(
            "create:main",
            "kaleidoscope_cookery:main",
            "kaleidoscope_extra:food",
            "mcwdoors:main"), bucket.tabs());
      assertEquals(ModGroupDef.UNGROUPED_ID, result.ownerByTabId().get("create:main"));
   }

   @Test
   void trailingBucketExistsEvenWhenEveryModHasSeveralTabs() {
      ModGroupResolver.Result result = ModGroupResolver.resolve(
            List.of("minecraft:building_blocks", "minecraft:decorations", "create:main", "create:logistics"),
            List.of());
      assertEquals(List.of("minecraft", "create", ModGroupDef.UNGROUPED_ID), result.ids());
      assertNotNull(result.group(ModGroupDef.UNGROUPED_ID));
      assertTrue(result.group(ModGroupDef.UNGROUPED_ID).tabs().isEmpty());
      assertEquals("create", result.homeOf("create:main"));
      assertEquals("minecraft", result.homeOf("minecraft:building_blocks"));
   }

   @Test
   void nameOnlyNamespaceDefinitionRenamesTheDefaultGroupWithoutClaimingTabs() {
      ModGroupResolver.Result result = ModGroupResolver.resolve(
            TABS, List.of(new ModGroupDef("create", "Mechanical", List.of())));
      assertEquals(List.of("minecraft", "create", ModGroupDef.UNGROUPED_ID), result.ids());
      ModGroupResolver.Group create = result.group("create");
      assertNotNull(create);
      assertEquals("Mechanical", create.name());
      assertFalse(create.custom());
      assertFalse(create.explicit());
      assertEquals(List.of("create:main", "create:logistics"), create.tabs());
      assertTrue(result.warnings().isEmpty());
   }

   @Test
   void nameOnlyBucketDefinitionNamesTheTrailingUngroupedGroup() {
      ModGroupResolver.Result result = ModGroupResolver.resolve(
            TABS, List.of(new ModGroupDef(ModGroupDef.UNGROUPED_ID, "Misc", List.of())));
      assertEquals(ModGroupDef.UNGROUPED_ID, result.ids().get(result.ids().size() - 1));
      ModGroupResolver.Group bucket = result.group(ModGroupDef.UNGROUPED_ID);
      assertNotNull(bucket);
      assertEquals("Misc", bucket.name());
      assertFalse(bucket.explicit());
      assertEquals(List.of(
            "kaleidoscope_cookery:main",
            "kaleidoscope_extra:food",
            "mcwdoors:main"), bucket.tabs());
      assertTrue(result.warnings().isEmpty());
   }

   @Test
   void nameOnlyDefaultGroupDoesNotAppearWhenAllItsTabsLiveElsewhere() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("create", "Mechanical", List.of()),
            new ModGroupDef("custom:holder", "Holder", List.of("create:main", "create:logistics")));
      ModGroupResolver.Result result = ModGroupResolver.resolve(TABS, defs);
      assertEquals(List.of("minecraft", "custom:holder", ModGroupDef.UNGROUPED_ID), result.ids());
      assertNull(result.group("create"));
   }
}
