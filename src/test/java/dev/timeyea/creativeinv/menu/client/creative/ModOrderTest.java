package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModOrderTest {
   @Test
   void normalizeDropsBlanksAndDuplicates() {
      assertEquals(List.of(), ModOrder.normalize(null));
      assertEquals(List.of(), ModOrder.normalize(List.of()));
      assertEquals(List.of("a", "b"), ModOrder.normalize(java.util.Arrays.asList("a", null, " ", "b", "a")));
   }

   @Test
   void applyFollowsStoredOrderAndKeepsUnknownGroupsAtTheEnd() {
      List<String> groups = List.of("minecraft", "create", "ae2", "jei");
      assertEquals(List.of("ae2", "create", "minecraft", "jei"), ModOrder.apply(groups, List.of("ae2", "create")));
      assertEquals(groups, ModOrder.apply(groups, List.of()));
      assertEquals(List.of("jei", "minecraft", "create", "ae2"), ModOrder.apply(groups, List.of("jei", "gone", "jei")));
   }

   @Test
   void movedAfterPlacesGroupBehindTarget() {
      List<String> order = List.of("a", "b", "c", "d");
      assertEquals(List.of("a", "c", "b", "d"), ModOrder.movedAfter(order, "c", "a"));
      assertEquals(List.of("a", "b", "c", "d"), ModOrder.movedAfter(order, "b", "a"));
      assertEquals(List.of("b", "c", "d", "a"), ModOrder.movedAfter(order, "a", "d"));
      assertEquals(List.of("c", "a", "b", "d"), ModOrder.movedAfter(order, "c", null));
   }

   @Test
   void movedAfterIgnoresUnknownGroups() {
      List<String> order = List.of("a", "b");
      assertEquals(order, ModOrder.movedAfter(order, "missing", "a"));
      assertEquals(order, ModOrder.movedAfter(order, "a", "missing"));
      assertTrue(ModOrder.movedAfter(null, "a", null).isEmpty());
   }

   @Test
   void movedToBackMovesGroupToTheEnd() {
      List<String> order = List.of("a", "b", "c");
      assertEquals(List.of("b", "c", "a"), ModOrder.movedToBack(order, "a"));
      assertEquals(List.of("a", "b", "c"), ModOrder.movedToBack(order, "c"));
      assertEquals(order, ModOrder.movedToBack(order, "missing"));
   }

   @Test
   void matchesIsCaseInsensitiveAndRequiresEveryToken() {
      assertTrue(ModOrder.matches("Create: Crafts & Additions", "createaddition", "crafts add"));
      assertTrue(ModOrder.matches("Macaw's Fences", "mcwfences", "FENCES mcw"));
      assertTrue(ModOrder.matches("Create", "create", "  "));
      assertTrue(ModOrder.matches(null, "ae2", "ae2"));
      assertTrue(ModOrder.matches(null, null, null));
      assertFalse(ModOrder.matches("Create", "create", "ae2"));
      assertFalse(ModOrder.matches("Create", "create", "crafts add"));
   }
}
