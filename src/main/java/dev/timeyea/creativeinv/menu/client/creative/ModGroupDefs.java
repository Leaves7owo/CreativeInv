package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Pure list transformations over {@link ModGroupDef}s. No files, Minecraft types or global state
 * live here; persistence and undo are the job of {@link CreativeGroupsConfig}.
 */
public final class ModGroupDefs {
   private ModGroupDefs() {
   }

   public static List<ModGroupDef> normalize(@Nullable List<ModGroupDef> defs) {
      if (defs == null || defs.isEmpty()) {
         return List.of();
      }
      List<ModGroupDef> out = new ArrayList<>(defs.size());
      Set<String> ids = new HashSet<>();
      Set<String> seenTabs = new HashSet<>();
      for (ModGroupDef def : defs) {
         if (def == null || !ids.add(def.id())) {
            continue;
         }
         List<String> tabs = new ArrayList<>();
         for (String tab : def.tabs()) {
            if (seenTabs.add(tab)) {
               tabs.add(tab);
            }
         }
         if (!def.custom() && tabs.isEmpty() && def.name() == null) {
            // Empty namespace groups disappear unless they only carry a name override; empty
            // custom groups stay for later drops.
            continue;
         }
         out.add(new ModGroupDef(def.id(), def.name(), tabs));
      }
      return List.copyOf(out);
   }

   @Nullable
   public static ModGroupDef find(@Nullable List<ModGroupDef> defs, @Nullable String key) {
      String wanted = ModGroupDef.normalizeId(key);
      if (defs == null || wanted == null) {
         return null;
      }
      for (ModGroupDef def : defs) {
         if (wanted.equals(def.id())) {
            return def;
         }
      }
      return null;
   }

   /** Chooses a stable, unused custom slug derived from the display name. */
   public static String nextSlug(@Nullable List<ModGroupDef> defs, @Nullable String name) {
      String base = slugify(name);
      Set<String> used = new HashSet<>();
      if (defs != null) {
         for (ModGroupDef def : defs) {
            if (def.custom()) {
               used.add(def.customId());
            }
         }
      }
      String candidate = base;
      int suffix = 2;
      while (used.contains(candidate)) {
         candidate = base + "-" + suffix;
         suffix++;
      }
      return candidate;
   }

   /**
    * Creates a custom group and takes the given tabs out of any group that previously held them.
    * The new group is appended to the definition list.
    */
   public static List<ModGroupDef> createGroup(
         @Nullable List<ModGroupDef> defs, @Nullable String name, @Nullable List<String> tabs) {
      List<ModGroupDef> base = normalize(defs);
      String display = name == null || name.trim().isEmpty() ? "Group" : name.trim();
      String slug = nextSlug(base, display);
      List<String> moving = ModGroupDef.normalizeTabs(tabs);
      List<ModGroupDef> out = new ArrayList<>(base.size() + 1);
      for (ModGroupDef def : base) {
         List<String> remaining = new ArrayList<>(def.tabs());
         remaining.removeAll(moving);
            if (def.custom() || !remaining.isEmpty() || def.name() != null) {
               out.add(def.withTabs(remaining));
            }
      }
      out.add(new ModGroupDef(ModGroupDef.CUSTOM_PREFIX + slug, display, moving));
      return normalize(out);
   }

   /**
    * Renames a custom group, or sets a name override on a default group. A default group without a
    * definition receives a name-only definition, which keeps its implicit tab membership and home
    * group untouched. Unknown custom groups cannot be renamed.
    */
   public static List<ModGroupDef> rename(@Nullable List<ModGroupDef> defs, @Nullable String key, @Nullable String name) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      if (wanted == null) {
         return base;
      }
      ModGroupDef existing = find(base, wanted);
      if (existing != null) {
         return replace(base, existing.id(), existing.withName(name));
      }
      if (name == null || name.trim().isEmpty() || wanted.startsWith(ModGroupDef.CUSTOM_PREFIX)) {
         return base;
      }
      List<ModGroupDef> out = new ArrayList<>(base.size() + 1);
      out.addAll(base);
      out.add(new ModGroupDef(wanted, name, List.of()));
      return normalize(out);
   }

   public static List<ModGroupDef> deleteGroup(@Nullable List<ModGroupDef> defs, @Nullable String key) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      if (wanted == null) {
         return base;
      }
      List<ModGroupDef> out = new ArrayList<>(base.size());
      for (ModGroupDef def : base) {
         if (!def.id().equals(wanted)) {
            out.add(def);
         }
      }
      return normalize(out);
   }

   /** Removes a single tab from a group; it then falls back to its own namespace group. */
   public static List<ModGroupDef> removeTab(
         @Nullable List<ModGroupDef> defs, @Nullable String key, @Nullable String tabId) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      String tab = trimToNull(tabId);
      if (wanted == null || tab == null) {
         return base;
      }
      tab = tab.toLowerCase(Locale.ROOT);
      ModGroupDef existing = find(base, wanted);
      if (existing == null || !existing.tabs().contains(tab)) {
         return base;
      }
      List<ModGroupDef> out = new ArrayList<>(base.size());
      for (ModGroupDef def : base) {
         if (!def.id().equals(wanted)) {
            out.add(def);
            continue;
         }
         List<String> tabs = new ArrayList<>(def.tabs());
         tabs.remove(tab);
         if (def.custom() || !tabs.isEmpty() || def.name() != null) {
            out.add(def.withTabs(tabs));
         }
      }
      return normalize(out);
   }

   /** Moves one tab inside a group, before {@code before} (or to the end when null). */
   public static List<ModGroupDef> reorderTab(
         @Nullable List<ModGroupDef> defs, @Nullable String key, @Nullable String moved, @Nullable String before) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      String tab = trimToNull(moved);
      if (wanted == null || tab == null) {
         return base;
      }
      tab = tab.toLowerCase(Locale.ROOT);
      ModGroupDef existing = find(base, wanted);
      if (existing == null || !existing.tabs().contains(tab)) {
         return base;
      }
      List<String> tabs = new ArrayList<>(existing.tabs());
      tabs.remove(tab);
      int at = before == null ? -1 : tabs.indexOf(before.toLowerCase(Locale.ROOT));
      if (at < 0) {
         tabs.add(tab);
      } else {
         tabs.add(at, tab);
      }
      return replace(base, existing.id(), existing.withTabs(tabs));
   }

   /**
    * Moves tabs as one ordered block into a group.
    *
    * <p>{@code targetExistingTabs} is the target group's complete tab list as currently shown; it
    * lets a namespace group without an explicit definition be materialized on first drop. A null
    * {@code targetTabId} means the start of the group (or the end when {@code after} is true).</p>
    */
   public static List<ModGroupDef> moveTabs(
         @Nullable List<ModGroupDef> defs,
         @Nullable List<String> moving,
         @Nullable String targetGroupId,
         @Nullable String targetTabId,
         boolean after,
         @Nullable List<String> targetExistingTabs) {
      List<ModGroupDef> base = normalize(defs);
      String target = ModGroupDef.normalizeId(targetGroupId);
      List<String> movingIds = ModGroupDef.normalizeTabs(moving);
      if (target == null || movingIds.isEmpty()) {
         return base;
      }
      if (target.startsWith(ModGroupDef.CUSTOM_PREFIX) && find(base, target) == null) {
         return base;
      }
      String targetTab = trimToNull(targetTabId);
      if (targetTab != null) {
         targetTab = targetTab.toLowerCase(Locale.ROOT);
         if (movingIds.contains(targetTab)) {
            return base;
         }
      }
      ModGroupDef existing = find(base, target);
      List<String> targetTabs = targetExistingTabs == null
            ? (existing == null ? new ArrayList<>() : new ArrayList<>(existing.tabs()))
            : new ArrayList<>(ModGroupDef.normalizeTabs(targetExistingTabs));
      targetTabs.removeAll(movingIds);
      int at;
      if (targetTab == null) {
         at = after ? targetTabs.size() : 0;
      } else {
         int index = targetTabs.indexOf(targetTab);
         if (index < 0) {
            return base;
         }
         at = index + (after ? 1 : 0);
      }
      targetTabs.addAll(at, movingIds);
      ModGroupDef nextTarget = new ModGroupDef(target, existing == null ? null : existing.name(), targetTabs);

      List<ModGroupDef> out = new ArrayList<>(base.size() + 1);
      boolean written = false;
      for (ModGroupDef def : base) {
         if (def.id().equals(target)) {
            if (!written) {
               out.add(nextTarget);
               written = true;
            }
            continue;
         }
         List<String> remaining = new ArrayList<>(def.tabs());
         remaining.removeAll(movingIds);
         if (def.custom() || !remaining.isEmpty() || def.name() != null) {
            out.add(def.withTabs(remaining));
         }
      }
      if (!written) {
         out.add(nextTarget);
      }
      return normalize(out);
   }

   /**
    * Search aliases: custom group display names indexed under every namespace that owns a tab in
    * the group. SearchCorpus expands these with its usual lowercase/compact/initials keys.
    */
   public static Map<String, Set<String>> aliases(@Nullable List<ModGroupDef> defs) {
      Map<String, Set<String>> out = new LinkedHashMap<>();
      if (defs == null) {
         return out;
      }
      for (ModGroupDef def : defs) {
         if (def == null || !def.custom() || def.name() == null) {
            continue;
         }
         for (String tab : def.tabs()) {
            String namespace = ModGroupDef.namespaceOf(tab);
            out.computeIfAbsent(namespace, ignored -> new LinkedHashSet<>()).add(def.name());
         }
      }
      return out;
   }

   /**
    * Resets an explicit default group back to its native tabs. If the definition also carries a
    * name override, the override is kept as a name-only definition so the group stays renamed.
    * Custom groups are not affected.
    */
   public static List<ModGroupDef> resetGroup(@Nullable List<ModGroupDef> defs, @Nullable String key) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      if (wanted == null) {
         return base;
      }
      ModGroupDef existing = find(base, wanted);
      if (existing == null || existing.custom()) {
         return base;
      }
      List<ModGroupDef> out = new ArrayList<>(base.size());
      for (ModGroupDef def : base) {
         if (!def.id().equals(wanted)) {
            out.add(def);
            continue;
         }
         if (def.name() != null) {
            out.add(def.withTabs(List.of()));
         }
      }
      return normalize(out);
   }

   /**
    * Drops the name override of a default group, restoring its natural displayed name while
    * keeping any explicit tab membership. A name-only definition disappears; custom groups are
    * not affected.
    */
   public static List<ModGroupDef> revertName(@Nullable List<ModGroupDef> defs, @Nullable String key) {
      List<ModGroupDef> base = normalize(defs);
      String wanted = ModGroupDef.normalizeId(key);
      if (wanted == null) {
         return base;
      }
      ModGroupDef existing = find(base, wanted);
      if (existing == null || existing.custom() || existing.name() == null) {
         return base;
      }
      return replace(base, existing.id(), existing.withName(null));
   }

   private static List<ModGroupDef> replace(List<ModGroupDef> defs, String id, ModGroupDef replacement) {
      List<ModGroupDef> out = new ArrayList<>(defs.size());
      for (ModGroupDef def : defs) {
         out.add(def.id().equals(id) ? replacement : def);
      }
      return normalize(out);
   }

   @Nullable
   private static String trimToNull(@Nullable String value) {
      if (value == null) {
         return null;
      }
      String trimmed = value.trim();
      return trimmed.isEmpty() ? null : trimmed;
   }

   private static String slugify(@Nullable String name) {
      if (name == null) {
         return "group";
      }
      String lower = name.trim().toLowerCase(Locale.ROOT);
      StringBuilder sb = new StringBuilder();
      boolean dash = false;
      for (int i = 0; i < lower.length() && sb.length() < 32; i++) {
         char c = lower.charAt(i);
         if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') {
            sb.append(c);
            dash = false;
         } else if (c == '\'' || c == '\u2019') {
            continue;
         } else if (sb.length() > 0 && !dash) {
            sb.append('-');
            dash = true;
         }
      }
      while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '-') {
         sb.setLength(sb.length() - 1);
      }
      return sb.length() == 0 ? "group" : sb.toString();
   }
}
