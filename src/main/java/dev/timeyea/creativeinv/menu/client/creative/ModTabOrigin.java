package dev.timeyea.creativeinv.menu.client.creative;

import org.jetbrains.annotations.Nullable;

/**
 * Pure origin rules for tabs shown in a group. A tab is "moved in" when its group is a default
 * group (namespace or the ungrouped bucket) and the tab's home group is a different group.
 * Custom groups have no native tabs, so they never mark their members as moved in.
 */
public final class ModTabOrigin {
   private ModTabOrigin() {
   }

   public static boolean movedIn(boolean groupCustom, String groupId, @Nullable String homeGroup) {
      return !groupCustom && homeGroup != null && !homeGroup.equals(groupId);
   }

   public static boolean movedIn(ModCatalog.Group group, ModCatalog.Tab tab) {
      return movedIn(group.custom(), group.id(), tab.homeGroup());
   }
}
