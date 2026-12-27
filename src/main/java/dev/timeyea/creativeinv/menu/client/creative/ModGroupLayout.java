package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Pure flat ordering for creative tab groups. Group order is a single list; there are no zones or
 * single-tab restrictions. The ungrouped bucket is reserved and always stays at the end.
 * Config migration happens in {@link CreativeConfig}.
 */
public final class ModGroupLayout {
   public static final Layout EMPTY = new Layout(List.of());

   private ModGroupLayout() {
   }

   public record Layout(List<String> order) {
      public Layout {
         order = fixLast(ModOrder.normalize(order));
      }

      public boolean known(@Nullable String group) {
         return group != null && this.order.contains(group);
      }
   }

   private static List<String> fixLast(List<String> order) {
      if (!order.contains(ModGroupDef.UNGROUPED_ID)) {
         return order;
      }
      List<String> out = new ArrayList<>(order.size());
      for (String id : order) {
         if (!ModGroupDef.UNGROUPED_ID.equals(id)) {
            out.add(id);
         }
      }
      out.add(ModGroupDef.UNGROUPED_ID);
      return List.copyOf(out);
   }

   private static boolean reserved(@Nullable String id) {
      return ModGroupDef.UNGROUPED_ID.equals(id);
   }

   /** Applies the stored order to the current default group order. */
   public static Layout resolve(List<String> groups, @Nullable List<String> stored) {
      return new Layout(ModOrder.apply(ModOrder.normalize(groups), stored));
   }

   public static Layout movedToTop(Layout layout, @Nullable String moved) {
      if (layout == null || moved == null || !layout.known(moved)) {
         return layout;
      }
      if (reserved(moved)) {
         return layout;
      }
      List<String> order = new ArrayList<>(layout.order());
      order.remove(moved);
      order.add(0, moved);
      return new Layout(order);
   }

   public static Layout movedToBottom(Layout layout, @Nullable String moved) {
      if (layout == null || moved == null || !layout.known(moved)) {
         return layout;
      }
      if (reserved(moved)) {
         return layout;
      }
      List<String> order = new ArrayList<>(layout.order());
      order.remove(moved);
      order.add(moved);
      return new Layout(order);
   }

   public static Layout movedAfter(Layout layout, @Nullable String moved, @Nullable String target) {
      if (layout == null || moved == null || target == null || moved.equals(target)
            || !layout.known(moved) || !layout.known(target)) {
         return layout;
      }
      if (reserved(moved) || reserved(target)) {
         return layout;
      }
      return new Layout(ModOrder.movedAfter(layout.order(), moved, target));
   }

   /**
    * Moves a batch of groups as one contiguous block, keeping their current relative order.
    * {@code target == null} means the start (or the end when {@code after} is true). Invalid
    * targets and no-op moves return the original layout unchanged.
    */
   public static Layout movedMany(
         Layout layout,
         @Nullable List<String> selected,
         @Nullable String target,
         boolean after) {
      if (layout == null || selected == null || selected.isEmpty()) {
         return layout;
      }
      Set<String> chosen = new LinkedHashSet<>(ModOrder.normalize(selected));
      chosen.remove(ModGroupDef.UNGROUPED_ID);
      List<String> moving = new ArrayList<>();
      for (String id : layout.order()) {
         if (chosen.contains(id)) {
            moving.add(id);
         }
      }
      if (moving.isEmpty()) {
         return layout;
      }
      List<String> remaining = new ArrayList<>(layout.order());
      remaining.removeAll(moving);
      if (reserved(target)) {
         // The bucket cannot be crossed: dropping on it places the block right before it.
         target = null;
         after = true;
      }
      int at;
      if (target == null) {
         at = after ? remaining.size() : 0;
      } else {
         int index = remaining.indexOf(target);
         if (index < 0) {
            return layout;
         }
         at = index + (after ? 1 : 0);
      }
      remaining.addAll(at, moving);
      Layout next = new Layout(remaining);
      return next.equals(layout) ? layout : next;
   }
}
