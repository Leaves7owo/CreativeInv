package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Pure tab-order reset rules. These only touch inside a group or tab order; group membership,
 * custom names and group order are left untouched.
 */
public final class ModTabOrderReset {
   private ModTabOrderReset() {
   }

   public record Plan(List<ModGroupDef> defs, List<String> tabOrder) {
      public Plan {
         defs = ModGroupDefs.normalize(defs);
         tabOrder = ModOrder.normalize(tabOrder);
      }

      public boolean changedFrom(@Nullable List<ModGroupDef> currentDefs, @Nullable List<String> currentTabOrder) {
         return !this.defs.equals(ModGroupDefs.normalize(currentDefs))
               || !this.tabOrder.equals(ModOrder.normalize(currentTabOrder));
      }
   }

   /**
    * Resets one group's tab order. An explicit group stores its tabs in the definition, so its
    * complete displayed tab set is materialized in default registry order. An implicit group (or a
    * name-only default definition) gets its tab ids removed from the global tab order instead.
    */
   public static Plan resetGroup(
         @Nullable List<ModGroupDef> defs,
         @Nullable String groupId,
         @Nullable List<String> groupTabIds,
         @Nullable List<String> registryTabOrder,
         @Nullable List<String> storedTabOrder) {
      List<ModGroupDef> base = ModGroupDefs.normalize(defs);
      String wanted = ModGroupDef.normalizeId(groupId);
      if (wanted == null) {
         return new Plan(base, storedTabOrder);
      }
      List<String> registry = ModOrder.normalize(registryTabOrder);
      Set<String> known = new LinkedHashSet<>(registry);
      List<String> shown = new ArrayList<>();
      for (String tab : ModOrder.normalize(groupTabIds)) {
         if (known.contains(tab)) {
            shown.add(tab);
         }
      }
      List<ModGroupDef> nextDefs = base;
      ModGroupDef def = ModGroupDefs.find(base, wanted);
      if (def != null && (def.custom() || !def.tabs().isEmpty())) {
         List<String> nextTabs = new ArrayList<>(sortedByRegistry(shown, registry));
         for (String tab : def.tabs()) {
            if (!known.contains(tab) && !nextTabs.contains(tab)) {
               nextTabs.add(tab);
            }
         }
         nextDefs = replace(base, def.id(), def.withTabs(nextTabs));
      }
      List<String> nextOrder = new ArrayList<>(ModOrder.normalize(storedTabOrder));
      nextOrder.removeAll(shown);
      return new Plan(nextDefs, nextOrder);
   }

   /** Resets every tab order: explicit definitions are materialized in registry order and the global order is cleared. */
   public static Plan resetAll(@Nullable List<ModGroupDef> defs, @Nullable List<String> registryTabOrder) {
      List<ModGroupDef> base = ModGroupDefs.normalize(defs);
      List<String> registry = ModOrder.normalize(registryTabOrder);
      Set<String> known = new LinkedHashSet<>(registry);
      ModGroupResolver.Result resolved = ModGroupResolver.resolve(registry, base);
      List<ModGroupDef> next = new ArrayList<>(base.size());
      for (ModGroupDef def : base) {
         if (!def.custom() && def.tabs().isEmpty()) {
            next.add(def);
            continue;
         }
         ModGroupResolver.Group group = resolved.group(def.id());
         List<String> shown = group == null ? List.of() : group.tabs();
         List<String> nextTabs = new ArrayList<>(sortedByRegistry(shown, registry));
         for (String tab : def.tabs()) {
            if (!known.contains(tab) && !nextTabs.contains(tab)) {
               nextTabs.add(tab);
            }
         }
         next.add(def.withTabs(nextTabs));
      }
      return new Plan(next, List.of());
   }

   public static boolean canResetGroup(
         @Nullable List<ModGroupDef> defs,
         @Nullable String groupId,
         @Nullable List<String> groupTabIds,
         @Nullable List<String> registryTabOrder,
         @Nullable List<String> storedTabOrder) {
      return resetGroup(defs, groupId, groupTabIds, registryTabOrder, storedTabOrder)
            .changedFrom(defs, storedTabOrder);
   }

   public static boolean canResetAll(
         @Nullable List<ModGroupDef> defs,
         @Nullable List<String> registryTabOrder,
         @Nullable List<String> storedTabOrder) {
      return resetAll(defs, registryTabOrder).changedFrom(defs, storedTabOrder);
   }

   /** Orders {@code tabs} by registry order; ids missing from the registry stay at the end in their original order. */
   public static List<String> sortedByRegistry(@Nullable List<String> tabs, @Nullable List<String> registryTabOrder) {
      List<String> source = ModOrder.normalize(tabs);
      List<String> registry = ModOrder.normalize(registryTabOrder);
      Map<String, Integer> index = new HashMap<>();
      for (int i = 0; i < registry.size(); i++) {
         index.putIfAbsent(registry.get(i), i);
      }
      List<String> known = new ArrayList<>();
      List<String> unknown = new ArrayList<>();
      for (String tab : source) {
         if (index.containsKey(tab)) {
            known.add(tab);
         } else {
            unknown.add(tab);
         }
      }
      known.sort((left, right) -> Integer.compare(index.get(left), index.get(right)));
      known.addAll(unknown);
      return List.copyOf(known);
   }

   private static List<ModGroupDef> replace(List<ModGroupDef> defs, String id, ModGroupDef replacement) {
      List<ModGroupDef> out = new ArrayList<>(defs.size());
      for (ModGroupDef def : defs) {
         out.add(def.id().equals(id) ? replacement : def);
      }
      return ModGroupDefs.normalize(out);
   }
}
