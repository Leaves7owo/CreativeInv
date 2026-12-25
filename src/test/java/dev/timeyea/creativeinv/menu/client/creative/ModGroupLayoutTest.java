package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModGroupLayoutTest {
   private static final List<String> GROUPS = List.of("minecraft", "create", "macaws", "bw");
   private static final Set<String> SINGLES = Set.of("macaws", "bw");

   @Test
   void defaultsPutMultiTabModsInPinnedAndSingleTabModsInTrailingBucket() {
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(GROUPS, SINGLES, null, null, false);
      assertEquals(List.of("minecraft", "create"), layout.pinned());
      assertEquals(List.of("macaws", "bw"), layout.bucket());
   }

   @Test
   void storedOrdersApplyInsideEachZoneAndUnknownIdsAreDropped() {
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(
            GROUPS, SINGLES, List.of("create", "gone"), List.of("bw", "macaws", "gone"), false);
      assertEquals(List.of("create", "minecraft"), layout.pinned());
      assertEquals(List.of("bw", "macaws"), layout.bucket());
      assertFalse(layout.known("gone"));
   }

   @Test
   void legacyCombinedOrderSplitsIntoPinnedAndBucket() {
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(
            GROUPS, SINGLES, List.of("macaws", "create", "bw", "minecraft"), List.of(), true);
      assertEquals(List.of("create", "minecraft"), layout.pinned());
      assertEquals(List.of("macaws", "bw"), layout.bucket());
   }

   @Test
   void explicitlyPinnedSingleTabModLeavesTheBucket() {
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(
            GROUPS, SINGLES, List.of("macaws"), List.of("bw"), false);
      assertEquals(List.of("macaws", "minecraft", "create"), layout.pinned());
      assertEquals(List.of("bw"), layout.bucket());
   }

   @Test
   void layoutDropsDuplicatesAndOverlapBetweenZones() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("a", "a", "b"), List.of("b", "c", "c"));
      assertEquals(List.of("a", "b"), layout.pinned());
      assertEquals(List.of("c"), layout.bucket());
      assertTrue(layout.inPinned("a"));
      assertFalse(layout.inBucket("b"));
   }

   @Test
   void movingSingleTabModsToTopPinsThemAndToBottomReturnsThemToTheBucket() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("minecraft", "create"), List.of("macaws", "bw"));
      ModGroupLayout.Layout top = ModGroupLayout.movedToTop(layout, "bw", true);
      assertEquals(List.of("bw", "minecraft", "create"), top.pinned());
      assertEquals(List.of("macaws"), top.bucket());

      ModGroupLayout.Layout bottom = ModGroupLayout.movedToBottom(layout, "macaws", true);
      assertEquals(layout.pinned(), bottom.pinned());
      assertEquals(List.of("bw", "macaws"), bottom.bucket());
   }

   @Test
   void multiTabModsMoveOnlyInsideThePinnedZone() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("minecraft", "create"), List.of("macaws"));
      ModGroupLayout.Layout top = ModGroupLayout.movedToTop(layout, "create", false);
      assertEquals(List.of("create", "minecraft"), top.pinned());
      assertEquals(List.of("macaws"), top.bucket());

      ModGroupLayout.Layout bottom = ModGroupLayout.movedToBottom(layout, "minecraft", false);
      assertEquals(List.of("create", "minecraft"), bottom.pinned());
      assertEquals(List.of("macaws"), bottom.bucket());
      assertEquals(layout, ModGroupLayout.movedToBottom(layout, "create", false));
   }

   @Test
   void insertingAfterPinnedTargetPinsSingleTabMods() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("a", "b", "c"), List.of("s", "t"));
      ModGroupLayout.Layout next = ModGroupLayout.movedAfterPinned(layout, "s", "b");
      assertEquals(List.of("a", "b", "s", "c"), next.pinned());
      assertEquals(List.of("t"), next.bucket());

      ModGroupLayout.Layout reordered = ModGroupLayout.movedAfterPinned(layout, "a", "c");
      assertEquals(List.of("b", "c", "a"), reordered.pinned());
      assertEquals(layout, ModGroupLayout.movedAfterPinned(layout, "s", "s"));
      assertEquals(layout, ModGroupLayout.movedAfterPinned(layout, "s", "missing"));
      assertEquals(layout, ModGroupLayout.movedAfterPinned(layout, "b", "a"));
   }

   @Test
   void insertingAfterBucketTargetReturnsPinnedSingleTabModToTheBucket() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(
            List.of("a", "s", "p"), List.of("x", "y"));
      ModGroupLayout.Layout next = ModGroupLayout.movedAfterBucket(layout, "s", "x");
      assertEquals(List.of("a", "p"), next.pinned());
      assertEquals(List.of("x", "s", "y"), next.bucket());

      ModGroupLayout.Layout reordered = ModGroupLayout.movedAfterBucket(layout, "x", "y");
      assertEquals(List.of("a", "s", "p"), reordered.pinned());
      assertEquals(List.of("y", "x"), reordered.bucket());
      assertEquals(layout, ModGroupLayout.movedAfterBucket(layout, "x", "x"));
      assertEquals(layout, ModGroupLayout.movedAfterBucket(layout, "s", "a"));
   }

   @Test
   void unknownGroupsNeverChangeTheLayout() {
      ModGroupLayout.Layout layout = new ModGroupLayout.Layout(List.of("a"), List.of("s"));
      assertEquals(layout, ModGroupLayout.movedToTop(layout, "missing", false));
      assertEquals(layout, ModGroupLayout.movedToBottom(layout, "missing", true));
      assertEquals(layout, ModGroupLayout.movedAfterPinned(layout, "missing", "a"));
      assertEquals(layout, ModGroupLayout.movedAfterBucket(layout, "missing", "s"));
   }
}
