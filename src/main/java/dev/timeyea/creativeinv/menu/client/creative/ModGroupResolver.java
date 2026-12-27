package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves a tab-level group configuration against the creative tabs that are actually installed.
 * Every registered tab belongs to exactly one group; tabs not claimed by a definition fall back to
 * their namespace group (multi-tab mods) or the trailing ungrouped bucket (single-tab mods). Custom
 * groups may be empty and are always kept; the ungrouped bucket is always appended last.
 */
public final class ModGroupResolver {
   private ModGroupResolver() {
   }

   public record Group(String id, boolean custom, @Nullable String name, List<String> tabs, boolean explicit) {
      public Group {
         tabs = List.copyOf(tabs);
      }
   }

   public record Result(
         List<Group> groups,
         Map<String, String> ownerByTabId,
         Map<String, String> homeByTabId,
         List<String> warnings) {
      public Result {
         groups = List.copyOf(groups);
         ownerByTabId = Collections.unmodifiableMap(new LinkedHashMap<>(ownerByTabId));
         homeByTabId = Collections.unmodifiableMap(new LinkedHashMap<>(homeByTabId));
         warnings = List.copyOf(warnings);
      }

      /** Compatibility constructor for callers that only care about the resolved groups. */
      public Result(List<Group> groups, Map<String, String> ownerByTabId, List<String> warnings) {
         this(groups, ownerByTabId, Map.of(), warnings);
      }

      @Nullable
      public Group group(@Nullable String id) {
         if (id == null) {
            return null;
         }
         for (Group group : this.groups) {
            if (group.id().equals(id)) {
               return group;
            }
         }
         return null;
      }

      public List<String> ids() {
         List<String> out = new ArrayList<>(this.groups.size());
         for (Group group : this.groups) {
            out.add(group.id());
         }
         return List.copyOf(out);
      }

      @Nullable
      public String homeOf(@Nullable String tabId) {
         return tabId == null ? null : this.homeByTabId.get(tabId);
      }
   }

   public static Result resolve(
         @Nullable List<String> registryTabOrder,
         @Nullable List<ModGroupDef> defs) {
      List<String> order = ModOrder.normalize(registryTabOrder);
      Set<String> known = new LinkedHashSet<>(order);
      Set<String> namespaces = new LinkedHashSet<>();
      Map<String, Integer> tabCountByNamespace = new LinkedHashMap<>();
      for (String tab : order) {
         String namespace = ModGroupDef.namespaceOf(tab);
         namespaces.add(namespace);
         tabCountByNamespace.merge(namespace, 1, Integer::sum);
      }
      Map<String, String> home = new LinkedHashMap<>();
      for (String tab : order) {
         String namespace = ModGroupDef.namespaceOf(tab);
         // A mod with a single creative tab belongs to the trailing ungrouped bucket; a mod with
         // several tabs has its own namespace group as home even after some tabs were moved away.
         home.put(tab, tabCountByNamespace.getOrDefault(namespace, 0) > 1
               ? namespace
               : ModGroupDef.UNGROUPED_ID);
      }
      List<String> warnings = new ArrayList<>();
      List<ModGroupDef> normalized = ModGroupDefs.normalize(defs);

      Map<String, GroupBuilder> groups = new LinkedHashMap<>();
      List<String> customOrder = new ArrayList<>();
      Map<String, String> owner = new LinkedHashMap<>();

      for (ModGroupDef def : normalized) {
         boolean ungrouped = ModGroupDef.UNGROUPED_ID.equals(def.id());
         if (!def.custom() && !ungrouped && !namespaces.contains(def.id())) {
            warnings.add("Group '" + def.id() + "' does not match an installed mod namespace and was ignored.");
            continue;
         }
         List<String> accepted = new ArrayList<>();
         for (String tab : def.tabs()) {
            if (!known.contains(tab)) {
               warnings.add("Tab '" + tab + "' of group '" + def.id() + "' is not installed and was ignored.");
               continue;
            }
            String previous = owner.putIfAbsent(tab, def.id());
            if (previous != null) {
               warnings.add("Tab '" + tab + "' is already owned by group '" + previous + "'.");
               continue;
            }
            accepted.add(tab);
         }
         if (!def.custom() && accepted.isEmpty() && !def.tabs().isEmpty()) {
            // An explicit definition whose tabs all vanished does not create a phantom group.
            // A tab-less definition with a name is a name override for the implicit default group
            // and stays available for unclaimed tabs.
            continue;
         }
         boolean explicit = def.custom() || !accepted.isEmpty();
         groups.put(def.id(), new GroupBuilder(def.id(), def.custom(), def.name(), accepted, explicit));
         if (def.custom()) {
            customOrder.add(def.id());
         }
      }

      for (String tab : order) {
         if (owner.containsKey(tab)) {
            continue;
         }
         String homeId = home.getOrDefault(tab, ModGroupDef.namespaceOf(tab));
         GroupBuilder builder = groups.get(homeId);
         if (builder == null) {
            builder = new GroupBuilder(homeId, false, null, new ArrayList<>(), false);
            groups.put(homeId, builder);
         }
         owner.put(tab, builder.id);
         builder.tabs.add(tab);
      }
      groups.putIfAbsent(ModGroupDef.UNGROUPED_ID,
            new GroupBuilder(ModGroupDef.UNGROUPED_ID, false, null, new ArrayList<>(), false));

      List<String> orderedIds = new ArrayList<>();
      for (String namespace : namespaces) {
         GroupBuilder builder = groups.get(namespace);
         if (builder != null && !builder.custom && !builder.id.equals(ModGroupDef.UNGROUPED_ID)
               && !builder.tabs.isEmpty()) {
            orderedIds.add(builder.id);
         }
      }
      for (String id : customOrder) {
         if (!orderedIds.contains(id)) {
            orderedIds.add(id);
         }
      }
      for (String id : groups.keySet()) {
         GroupBuilder builder = groups.get(id);
         if (builder != null && !id.equals(ModGroupDef.UNGROUPED_ID) && !orderedIds.contains(id)
               && (builder.custom || !builder.tabs.isEmpty())) {
            orderedIds.add(id);
         }
      }
      orderedIds.add(ModGroupDef.UNGROUPED_ID);

      List<Group> out = new ArrayList<>(orderedIds.size());
      for (String id : orderedIds) {
         GroupBuilder builder = groups.get(id);
         if (builder != null) {
            out.add(new Group(builder.id, builder.custom, builder.name, builder.tabs, builder.explicit));
         }
      }
      return new Result(out, owner, home, warnings);
   }

   private static final class GroupBuilder {
      private final String id;
      private final boolean custom;
      private final @Nullable String name;
      private final List<String> tabs;
      private final boolean explicit;

      private GroupBuilder(String id, boolean custom, @Nullable String name, List<String> tabs, boolean explicit) {
         this.id = id;
         this.custom = custom;
         this.name = name;
         this.tabs = tabs;
         this.explicit = explicit;
      }
   }
}
