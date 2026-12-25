package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Pure two-zone layout for the creative sidebar's first level.
 *
 * <p>The pinned zone ({@code pinned}) contains every multi-tab mod plus single-tab mods the user
 * explicitly moved there. The trailing "other mods" bucket ({@code bucket}) holds single-tab mods
 * by default. Keeping the zones explicit means rendering, menu actions and config migration all
 * share one deterministic model instead of inferring ownership from positions.</p>
 */
public final class ModGroupLayout {
   public static final Layout EMPTY = new Layout(List.of(), List.of());

   private ModGroupLayout() {
   }

   public record Layout(List<String> pinned, List<String> bucket) {
      public Layout {
         List<String> fixed = ModOrder.normalize(pinned);
         List<String> rest = new ArrayList<>(ModOrder.normalize(bucket));
         rest.removeAll(fixed);
         pinned = fixed;
         bucket = List.copyOf(rest);
      }

      public boolean inPinned(@Nullable String group) {
         return group != null && this.pinned.contains(group);
      }

      public boolean inBucket(@Nullable String group) {
         return group != null && this.bucket.contains(group);
      }

      public boolean known(@Nullable String group) {
         return this.inPinned(group) || this.inBucket(group);
      }
   }

   /**
    * Resolves the layout from the currently registered groups.
    *
    * @param groups       first-level groups in their default registry order
    * @param singleGroups namespaces that currently expose exactly one tab (never {@code minecraft})
    * @param storedPinned stored pinned order, also the legacy combined order in old configs
    * @param storedBucket stored bucket order
    * @param legacy       true when the config only carries the pre-0.13 combined {@code modOrder}
    */
   public static Layout resolve(
         List<String> groups,
         Set<String> singleGroups,
         @Nullable List<String> storedPinned,
         @Nullable List<String> storedBucket,
         boolean legacy) {
      List<String> defaults = ModOrder.normalize(groups);
      Set<String> singles = singleGroups == null ? Set.of() : singleGroups;
      List<String> pinnedSeed = ModOrder.normalize(storedPinned);
      List<String> bucketSeed = ModOrder.normalize(storedBucket);
      if (legacy) {
         // Old configs stored every namespace in one flat list. Keep multi-tab mods pinned in
         // their old relative order and move single-tab mods into the bucket in their old order.
         List<String> legacyPinned = new ArrayList<>();
         List<String> legacyBucket = new ArrayList<>();
         for (String id : pinnedSeed) {
            if (singles.contains(id)) {
               legacyBucket.add(id);
            } else {
               legacyPinned.add(id);
            }
         }
         List<String> pinnedDefaults = new ArrayList<>();
         List<String> bucketDefaults = new ArrayList<>();
         for (String id : defaults) {
            (singles.contains(id) ? bucketDefaults : pinnedDefaults).add(id);
         }
         return new Layout(ModOrder.apply(pinnedDefaults, legacyPinned), ModOrder.apply(bucketDefaults, legacyBucket));
      }

      List<String> pinnedDefaults = new ArrayList<>();
      for (String id : defaults) {
         if (!singles.contains(id) || pinnedSeed.contains(id)) {
            pinnedDefaults.add(id);
         }
      }
      List<String> pinned = ModOrder.apply(pinnedDefaults, pinnedSeed);
      List<String> bucketDefaults = new ArrayList<>();
      for (String id : defaults) {
         if (singles.contains(id) && !pinned.contains(id)) {
            bucketDefaults.add(id);
         }
      }
      List<String> bucket = ModOrder.apply(bucketDefaults, bucketSeed);
      return new Layout(pinned, bucket);
   }

   /** Moves the group to the front of the pinned zone (single-tab mods thereby leave the bucket). */
   public static Layout movedToTop(Layout layout, String moved, boolean single) {
      if (moved == null || !layout.known(moved)) {
         return layout;
      }
      List<String> pinned = new ArrayList<>(layout.pinned());
      List<String> bucket = new ArrayList<>(layout.bucket());
      pinned.remove(moved);
      bucket.remove(moved);
      pinned.add(0, moved);
      return new Layout(pinned, bucket);
   }

   /** Multi-tab mods move to the pinned end; single-tab mods always end up at the bucket end. */
   public static Layout movedToBottom(Layout layout, String moved, boolean single) {
      if (moved == null || !layout.known(moved)) {
         return layout;
      }
      List<String> pinned = new ArrayList<>(layout.pinned());
      List<String> bucket = new ArrayList<>(layout.bucket());
      pinned.remove(moved);
      bucket.remove(moved);
      if (single) {
         bucket.add(moved);
      } else {
         pinned.add(moved);
      }
      return new Layout(pinned, bucket);
   }

   /** Inserts the group right after a pinned target, pinning single-tab mods in the process. */
   public static Layout movedAfterPinned(Layout layout, String moved, @Nullable String target) {
      if (moved == null || target == null || moved.equals(target) || !layout.inPinned(target) || !layout.known(moved)) {
         return layout;
      }
      List<String> pinned = new ArrayList<>(layout.pinned());
      List<String> bucket = new ArrayList<>(layout.bucket());
      pinned.remove(moved);
      bucket.remove(moved);
      int at = pinned.indexOf(target);
      if (at < 0) {
         return layout;
      }
      pinned.add(at + 1, moved);
      return new Layout(pinned, bucket);
   }

   /** Inserts the group right after a bucket target, returning a pinned single-tab mod to the bucket. */
   public static Layout movedAfterBucket(Layout layout, String moved, @Nullable String target) {
      if (moved == null || target == null || moved.equals(target) || !layout.inBucket(target) || !layout.known(moved)) {
         return layout;
      }
      List<String> pinned = new ArrayList<>(layout.pinned());
      List<String> bucket = new ArrayList<>(layout.bucket());
      pinned.remove(moved);
      bucket.remove(moved);
      int at = bucket.indexOf(target);
      if (at < 0) {
         return layout;
      }
      bucket.add(at + 1, moved);
      return new Layout(pinned, bucket);
   }
}
