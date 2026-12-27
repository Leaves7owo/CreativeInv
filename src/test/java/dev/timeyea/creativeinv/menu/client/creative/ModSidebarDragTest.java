package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModSidebarDragTest {
   private static final List<ModSidebarDrag.Row> ROWS = List.of(
         new ModSidebarDrag.Row("g", null, 14),
         new ModSidebarDrag.Row("g", "a", 20),
         new ModSidebarDrag.Row("g", "b", 20),
         new ModSidebarDrag.Row("g", "c", 20),
         new ModSidebarDrag.Row("other", null, 14),
         new ModSidebarDrag.Row("other", "x", 20));

   @Test
   void movingDownPlacesTheLineAboveTheNextRow() {
      ModSidebarDrag.Drop drop = ModSidebarDrag.locate(ROWS, "g", "a", List.of("a", "b", "c"), 50);
      assertTrue(drop.changed());
      assertEquals("c", drop.beforeTabId());
      assertEquals(54, drop.contentLineY());
   }

   @Test
   void movingUpPlacesTheLineAboveTheFirstRow() {
      ModSidebarDrag.Drop drop = ModSidebarDrag.locate(ROWS, "g", "c", List.of("a", "b", "c"), 15);
      assertTrue(drop.changed());
      assertEquals("a", drop.beforeTabId());
      assertEquals(14, drop.contentLineY());
   }

   @Test
   void movingToTheEndPlacesTheLineAfterTheLastTab() {
      ModSidebarDrag.Drop drop = ModSidebarDrag.locate(ROWS, "g", "a", List.of("a", "b", "c"), 100);
      assertTrue(drop.changed());
      assertEquals(null, drop.beforeTabId());
      assertEquals(74, drop.contentLineY());
   }

   @Test
   void droppingAtTheOriginalPositionShowsNoLine() {
      ModSidebarDrag.Drop drop = ModSidebarDrag.locate(ROWS, "g", "a", List.of("a", "b", "c"), 10);
      assertFalse(drop.changed());
      assertEquals(-1, drop.contentLineY());

      ModSidebarDrag.Drop middle = ModSidebarDrag.locate(ROWS, "g", "b", List.of("a", "b", "c"), 35);
      assertFalse(middle.changed());
      assertEquals(-1, middle.contentLineY());
   }

   @Test
   void groupsWithoutAnotherMovableTabOrUnknownTabsCannotDrop() {
      List<ModSidebarDrag.Row> single = List.of(
            new ModSidebarDrag.Row("g", null, 14),
            new ModSidebarDrag.Row("g", "a", 20));
      assertFalse(ModSidebarDrag.locate(single, "g", "a", List.of("a"), 20).changed());
      assertFalse(ModSidebarDrag.locate(ROWS, "g", "missing", List.of("a", "b", "c"), 20).changed());
      assertFalse(ModSidebarDrag.locate(ROWS, "none", "a", List.of("a", "b", "c"), 20).changed());
   }
}
