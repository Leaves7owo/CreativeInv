package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.compat.ForgeCompat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable catalog consumed by the mod management panel. Groups are a flat list of tab-level
 * groups; this class only maps creative tabs into display rows.
 */
public final class ModCatalog {
   private ModCatalog() {
   }

   public record Tab(CreativeModeTab tab, Component label, boolean movable, @Nullable String id,
         @Nullable String namespace, @Nullable String homeGroup) {
      public Tab(CreativeModeTab tab, Component label, boolean movable) {
         this(tab, label, movable, null, null, null);
      }

      public Tab(CreativeModeTab tab, Component label, boolean movable, @Nullable String id,
            @Nullable String namespace) {
         this(tab, label, movable, id, namespace, null);
      }
   }

   public record Group(String id, Component label, List<Tab> tabs, boolean custom, Component defaultLabel) {
      public Group {
         tabs = List.copyOf(tabs);
         if (defaultLabel == null) {
            defaultLabel = label;
         }
      }

      public Group(String id, Component label, List<Tab> tabs, boolean custom) {
         this(id, label, tabs, custom, label);
      }

      /** Every non-empty group exposes its tab rows in the management panel. */
      public boolean hasTabs() {
         return !this.tabs.isEmpty();
      }

      /** True for the trailing fallback bucket that gathers single-tab mods. */
      public boolean ungrouped() {
         return ModGroupDef.UNGROUPED_ID.equals(this.id);
      }
   }

   public record Model(ModGroupLayout.Layout layout, List<Group> groups) {
      public Model {
         groups = List.copyOf(groups);
      }

      public Set<String> knownGroups() {
         Set<String> out = new LinkedHashSet<>();
         for (Group group : this.groups) {
            out.add(group.id());
         }
         return out;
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
   }

   public static Model build(
         ModGroupLayout.Layout layout,
         List<CreativeModeTab> registryTabs,
         Map<String, Component> defaultLabels,
         @Nullable List<String> tabOrder,
         ModGroupResolver.Result resolved) {
      java.util.Map<String, CreativeModeTab> byId = new java.util.LinkedHashMap<>();
      for (CreativeModeTab tab : registryTabs) {
         String id = TabOrder.id(tab);
         if (id != null) {
            byId.put(id, tab);
         }
      }
      List<Group> groups = new ArrayList<>();
      for (String id : layout.order()) {
         ModGroupResolver.Group spec = resolved.group(id);
         if (spec == null) {
            continue;
         }
         List<Tab> tabs = new ArrayList<>();
         if (spec.explicit() || spec.custom()) {
            for (String tabId : spec.tabs()) {
               CreativeModeTab tab = byId.get(tabId);
               if (tab != null) {
                  tabs.add(tab(tab, tabId, resolved));
               }
            }
         } else {
            List<CreativeModeTab> source = new ArrayList<>();
            for (String tabId : spec.tabs()) {
               CreativeModeTab tab = byId.get(tabId);
               if (tab != null) {
                  source.add(tab);
               }
            }
            for (CreativeModeTab tab : TabOrder.apply(source, tabOrder == null ? List.of() : tabOrder)) {
               String tabId = TabOrder.id(tab);
               tabs.add(tab(tab, tabId, resolved));
            }
         }
         if (tabs.isEmpty() && !spec.custom() && !spec.id().equals(ModGroupDef.UNGROUPED_ID)) {
            continue;
         }
         Component natural = naturalLabel(spec, defaultLabels);
         Component label = spec.name() != null && !spec.name().isBlank()
               ? Component.literal(spec.name())
               : natural;
         groups.add(new Group(spec.id(), label, tabs, spec.custom(), natural));
      }
      return new Model(layout, groups);
   }

   private static Component naturalLabel(ModGroupResolver.Group spec, @Nullable Map<String, Component> labels) {
      if (ModGroupDef.UNGROUPED_ID.equals(spec.id())) {
         return Component.translatable("creativeinv.modmanage.ungrouped");
      }
      Component label = labels == null ? null : labels.get(spec.id());
      if (label != null) {
         return label;
      }
      String id = spec.id();
      String fallbackId = id.startsWith(ModGroupDef.CUSTOM_PREFIX) ? id.substring(ModGroupDef.CUSTOM_PREFIX.length()) : id;
      return Component.literal(ModGroupLabels.fallbackName(fallbackId, ForgeCompat.modName(fallbackId)));
   }

   private static Tab tab(CreativeModeTab tab, String tabId, ModGroupResolver.Result resolved) {
      return new Tab(tab, tabLabel(tab), TabOrder.movable(tab), tabId, ModGroupDef.namespaceOf(tabId),
            resolved.homeByTabId().get(tabId));
   }

   public static Component tabLabel(CreativeModeTab tab) {
      if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
         return Component.translatable("container.inventory");
      }
      return Component.literal(ChatFormatting.stripFormatting(tab.getDisplayName().getString()));
   }
}
