package dev.timeyea.creativeinv.menu.client.creative;

import java.util.List;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Pure search rules for the mod management panel (group names, mod namespaces and tab titles). */
public final class ModPanelFilter {
   private ModPanelFilter() {
   }

   public static boolean matchesGroup(ModCatalog.Group group, @Nullable String query) {
      if (query == null || query.isBlank()) {
         return true;
      }
      if (matchesGroupName(group, query)) {
         return true;
      }
      for (ModCatalog.Tab tab : group.tabs()) {
         if (matchesTab(tab, group.id(), query)) {
            return true;
         }
      }
      return false;
   }

   public static boolean matchesGroupName(ModCatalog.Group group, @Nullable String query) {
      if (ModOrder.matches(group.label().getString(), group.id(), query)) {
         return true;
      }
      for (ModCatalog.Tab tab : group.tabs()) {
         if (ModOrder.matches(null, tab.namespace(), query)) {
            return true;
         }
      }
      return false;
   }

   public static boolean matchesTab(ModCatalog.Tab tab, String defaultNamespace, @Nullable String query) {
      String namespace = tab.namespace() != null ? tab.namespace() : defaultNamespace;
      return ModOrder.matches(tab.label().getString(), namespace, query);
   }

   public static List<ModCatalog.Tab> matchingTabs(ModCatalog.Group group, @Nullable String query) {
      if (query == null || query.isBlank()) {
         return group.tabs();
      }
      return group.tabs().stream().filter(tab -> matchesTab(tab, group.id(), query)).toList();
   }
}
