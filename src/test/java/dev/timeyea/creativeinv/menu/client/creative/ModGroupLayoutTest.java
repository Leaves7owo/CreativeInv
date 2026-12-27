package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModGroupLayoutTest {
   private static final List<String> GROUPS = List.of("minecraft", "create", "custom:macaw", "jei");

   @Test
   void resolveKeepsDefaultOrderAndAppliesStoredOrder() {
      assertEquals(GROUPS, ModGroupLayout.resolve(GROUPS, null).order());

      ModGroupLayout.Layout layout = ModGroupLayout.resolve(
            GROUPS, List.of("jei", "gone", "custom:macaw", "jei"));
      assertEquals(List.of("jei", "custom:macaw", "minecraft", "create"), layout.order());
      assertFalse(layout.known("gone"));
   }

   @Test
   void layoutDropsDuplicates() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a", "a", "b", " ", "c", "b"));
      assertEquals(List.of("a", "b", "c"), layout.order());
      assertTrue(layout.known("a"));
      assertFalse(layout.known("missing"));
      assertFalse(layout.known(null));
   }

   @Test
   void movingToTopAndBottomIgnoresUnknownGroups() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a", "b", "c"));
      assertEquals(List.of("c", "a", "b"), ModGroupLayout.movedToTop(layout, "c").order());
      assertEquals(List.of("a", "b", "c"), ModGroupLayout.movedToBottom(layout, "c").order());
      assertEquals(List.of("a", "c", "b"), ModGroupLayout.movedToBottom(layout, "b").order());
      assertEquals(layout, ModGroupLayout.movedToTop(layout, "missing"));
      assertEquals(layout, ModGroupLayout.movedToBottom(layout, "missing"));
      assertEquals(layout, ModGroupLayout.movedToTop(layout, null));
   }

   @Test
   void movedAfterPlacesOneGroupBehindItsTarget() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a", "b", "c", "d"));
      assertEquals(List.of("a", "c", "b", "d"), ModGroupLayout.movedAfter(layout, "c", "a").order());
      assertEquals(List.of("a", "b", "d", "c"), ModGroupLayout.movedAfter(layout, "c", "d").order());
      assertEquals(layout, ModGroupLayout.movedAfter(layout, "a", "a"));
      assertEquals(layout, ModGroupLayout.movedAfter(layout, "a", "missing"));
      assertEquals(layout, ModGroupLayout.movedAfter(layout, "missing", "b"));
      assertEquals(layout, ModGroupLayout.movedAfter(layout, "a", null));
   }

   @Test
   void movedManyKeepsSelectedGroupsInDisplayOrder() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("a", "b", "c", "d", "s", "t"));

      ModGroupLayout.Layout next = ModGroupLayout.movedMany(
            layout, List.of("d", "b"), "a", true);
      assertEquals(List.of("a", "b", "d", "c", "s", "t"), next.order());

      ModGroupLayout.Layout front = ModGroupLayout.movedMany(
            layout, List.of("t", "c", "s"), null, false);
      assertEquals(List.of("c", "s", "t", "a", "b", "d"), front.order());

      ModGroupLayout.Layout end = ModGroupLayout.movedMany(
            layout, List.of("a", "s"), null, true);
      assertEquals(List.of("b", "c", "d", "t", "a", "s"), end.order());
   }

   @Test
   void movedManyPlacesBlockBeforeOrAfterTarget() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a", "b", "c", "d"));
      assertEquals(List.of("a", "d", "b", "c"),
            ModGroupLayout.movedMany(layout, List.of("d", "a"), "b", false).order());
      assertEquals(List.of("b", "a", "c", "d"),
            ModGroupLayout.movedMany(layout, List.of("a", "c"), "b", true).order());
   }

   @Test
   void movedManyRejectsInvalidTargetsAndNoOps() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a", "b", "c"));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of(), "a", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, null, "a", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("missing"), "a", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("a"), "missing", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("a", "b"), "a", false));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("a"), "a", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("a"), "b", false));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("b"), "a", true));
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of("c"), "b", true));
      assertEquals(List.of("b", "a", "c"), ModGroupLayout.movedMany(layout, List.of("a"), "b", true).order());
      assertEquals(List.of("b", "c", "a"), ModGroupLayout.movedMany(layout, List.of("a"), "c", true).order());
   }

   @Test
   void ungroupedBucketAlwaysStaysLastAndCannotBeMoved() {
      String bucket = ModGroupDef.UNGROUPED_ID;
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of(bucket, "a", "b"));
      assertEquals(List.of("a", "b", bucket), layout.order());

      assertEquals(layout, ModGroupLayout.movedToTop(layout, bucket));
      assertEquals(layout, ModGroupLayout.movedToBottom(layout, bucket));
      assertEquals(layout, ModGroupLayout.movedAfter(layout, "a", bucket));
      assertEquals(List.of("b", "a", bucket), ModGroupLayout.movedToBottom(layout, "a").order());
      assertEquals(List.of("b", "a", bucket), new ModGroupLayout.Layout(
            ModGroupLayout.resolve(List.of("a", "b", bucket), List.of(bucket, "b", "a")).order()).order());

      assertEquals(List.of("b", "a", bucket),
            ModGroupLayout.movedMany(layout, List.of("a", bucket), "b", true).order());
      assertEquals(List.of("b", "a", bucket),
            ModGroupLayout.movedMany(layout, List.of("a"), bucket, false).order());
      assertEquals(layout, ModGroupLayout.movedMany(layout, List.of(bucket), "a", false));
   }
}
