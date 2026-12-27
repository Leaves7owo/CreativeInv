package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModTabOrderResetTest {
   private static final List<String> REGISTRY = List.of("a:one", "a:two", "b:one", "b:two", "c:one");

   @Test
   void resetsAnExplicitGroupToRegistryOrderAndKeepsUnknownTabsAtTheEnd() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("custom:x", "X", List.of("b:two", "gone:x", "a:one")));
      List<String> shown = List.of("b:two", "gone:x", "a:one");
      List<String> stored = List.of("a:one", "b:two");

      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(defs, "custom:x", shown, REGISTRY, stored);

      assertEquals(List.of("a:one", "b:two", "gone:x"), ModGroupDefs.find(plan.defs(), "custom:x").tabs());
      assertEquals(List.of(), plan.tabOrder());
      assertTrue(plan.changedFrom(defs, stored));
      assertFalse(ModTabOrderReset.canResetGroup(
            plan.defs(), "custom:x", ModGroupDefs.find(plan.defs(), "custom:x").tabs(), REGISTRY, plan.tabOrder()));
   }

   @Test
   void resetsAnImplicitNamespaceGroupThroughTheGlobalOrder() {
      List<ModGroupDef> defs = List.of();
      List<String> stored = List.of("b:two", "b:one", "a:one");

      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(
            defs, "b", List.of("b:two", "b:one"), REGISTRY, stored);

      assertEquals(List.of(), plan.defs());
      assertEquals(List.of("a:one"), plan.tabOrder());
      assertTrue(ModTabOrderReset.canResetGroup(
            defs, "b", List.of("b:two", "b:one"), REGISTRY, stored));
      assertFalse(ModTabOrderReset.canResetGroup(
            plan.defs(), "b", List.of("b:one", "b:two"), REGISTRY, plan.tabOrder()));
   }

   @Test
   void nameOnlyDefaultDefinitionBehavesLikeAnImplicitGroup() {
      List<ModGroupDef> defs = List.of(new ModGroupDef("b", "Custom", List.of()));
      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(
            defs, "b", List.of("b:two", "b:one"), REGISTRY, List.of("b:two", "b:one"));

      assertEquals(defs, plan.defs());
      assertEquals(List.of(), plan.tabOrder());
   }

   @Test
   void resetAllMaterializesExplicitGroupsAndClearsTheGlobalOrder() {
      List<ModGroupDef> defs = List.of(
            new ModGroupDef("custom:x", "X", List.of("c:one", "a:two")),
            new ModGroupDef("b", "B", List.of()));
      List<String> stored = List.of("b:two", "a:one");

      ModTabOrderReset.Plan plan = ModTabOrderReset.resetAll(defs, REGISTRY);

      assertEquals(List.of("a:two", "c:one"), ModGroupDefs.find(plan.defs(), "custom:x").tabs());
      assertEquals(List.of(), ModGroupDefs.find(plan.defs(), "b").tabs());
      assertEquals("B", ModGroupDefs.find(plan.defs(), "b").name());
      assertEquals(List.of(), plan.tabOrder());
      assertTrue(ModTabOrderReset.canResetAll(defs, REGISTRY, stored));
      assertFalse(ModTabOrderReset.canResetAll(plan.defs(), REGISTRY, plan.tabOrder()));
   }

   @Test
   void explicitDefaultGroupUsesItsWholeDisplayedTabSet() {
      List<ModGroupDef> defs = List.of(new ModGroupDef("b", null, List.of("b:two", "a:one")));
      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(
            defs, "b", List.of("b:two", "a:one"), REGISTRY, List.of());
      assertEquals(List.of("a:one", "b:two"), ModGroupDefs.find(plan.defs(), "b").tabs());
   }

   @Test
   void defaultOrderProducesNoChange() {
      List<ModGroupDef> defs = List.of(new ModGroupDef("b", null, List.of("b:one", "b:two")));
      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(
            defs, "b", List.of("b:one", "b:two"), REGISTRY, List.of());
      assertEquals(defs, plan.defs());
      assertEquals(List.of(), plan.tabOrder());
      assertFalse(plan.changedFrom(defs, List.of()));
   }

   @Test
   void sortedByRegistryKeepsUnknownTabsAtTheEnd() {
      assertEquals(
            List.of("a:one", "b:two", "gone:x"),
            ModTabOrderReset.sortedByRegistry(List.of("b:two", "gone:x", "a:one"), REGISTRY));
   }
}
