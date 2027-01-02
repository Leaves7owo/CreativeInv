package dev.timeyea.creativeinv.menu.client.creative;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.timeyea.creativeinv.core.ConfigWriter;
import dev.timeyea.creativeinv.core.JsonFiles;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.menu.client.creative.search.SearchEngine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

/**
 * Hand-editable group storage ({@code config/creativeinv-groups.json}) with a session-scoped
 * in-memory undo history. Since schema 2 the file stores explicit tab-id lists instead of icons,
 * anchors or mod namespaces; the old schema is migrated once when the creative tab registry is
 * available.
 */
public final class CreativeGroupsConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("creativeinv-groups.json");
   private static final int SCHEMA = 2;
   private static @Nullable CreativeEditHistory session;
   private static List<ModGroupDef> definitions = List.of();
   private static @Nullable List<CreativeGroupsCodec.LegacyGroup> legacy;
   private static boolean loaded;
   private static final int SAVE_DELAY_TICKS = 20;
   private static volatile long editGeneration;
   private static volatile long persistedGeneration;
   private static int dirtyTicks;
   private static @Nullable Map<String, Set<String>> aliasCache;

   private CreativeGroupsConfig() {
   }

   public static void load() {
      ConfigWriter.awaitIdle();
      loaded = true;
      legacy = null;
      editGeneration = 0;
      persistedGeneration = 0;
      dirtyTicks = 0;
      aliasCache = null;
      clearSessionHistory();
      if (!Files.isRegularFile(FILE)) {
         definitions = List.of();
         return;
      }
      try {
         String text = Files.readString(FILE, StandardCharsets.UTF_8);
         JsonElement rootElement = JsonParser.parseString(text);
         if (!rootElement.isJsonObject()) {
            ModContext.LOGGER.warn("Could not read {}: root is not a JSON object", FILE);
            JsonFiles.backupCorrupt(FILE);
            definitions = List.of();
            return;
         }
         JsonObject root = rootElement.getAsJsonObject();
         CreativeGroupsCodec.Parsed parsed;
         try {
            parsed = CreativeGroupsCodec.parse(root);
         } catch (IllegalArgumentException e) {
            ModContext.LOGGER.warn("Could not read {}: missing groups array", FILE);
            JsonFiles.backupCorrupt(FILE);
            definitions = List.of();
            return;
         }
         if (parsed.modern()) {
            definitions = parsed.definitions();
         } else {
            legacy = parsed.legacy();
            definitions = List.of();
         }
         if (parsed.needsRewrite()) {
            markDirty();
            flush();
         }
      } catch (IOException | RuntimeException e) {
         ModContext.LOGGER.warn("Could not read {}", FILE, e);
         JsonFiles.backupCorrupt(FILE);
         definitions = List.of();
         legacy = null;
      }
   }

   /**
    * Converts schema-1 mod-namespace groups into schema-2 explicit tab lists. Runs once, when the
    * creative tab registry is available; stale group ids in the flat order are remapped.
    */
   public static void migrateLegacy(List<String> registryTabIds, Map<String, String> defaultLabels) {
      ensureLoaded();
      if (legacy == null) {
         return;
      }
      List<String> order = ModOrder.normalize(registryTabIds);
      Map<String, List<String>> byNamespace = new LinkedHashMap<>();
      for (String tab : order) {
         byNamespace.computeIfAbsent(ModGroupDef.namespaceOf(tab), ignored -> new ArrayList<>()).add(tab);
      }
      List<ModGroupDef> out = new ArrayList<>();
      Map<String, String> remap = new LinkedHashMap<>();
      for (CreativeGroupsCodec.LegacyGroup old : legacy) {
         List<String> tabs = new ArrayList<>();
         String newId;
         String name;
         String oldKey;
         if (old.anchor() != null && !old.anchor().isBlank()) {
            String anchor = old.anchor().trim().toLowerCase(Locale.ROOT);
            boolean inert = old.name() == null && old.members().isEmpty();
            if (inert) {
               continue;
            }
            List<String> namespaces = new ArrayList<>();
            namespaces.add(anchor);
            for (String member : old.members()) {
               String ns = member.trim().toLowerCase(Locale.ROOT);
               if (!ns.isEmpty() && !namespaces.contains(ns)) {
                  namespaces.add(ns);
               }
            }
            for (String ns : namespaces) {
               List<String> found = byNamespace.get(ns);
               if (found != null) {
                  tabs.addAll(found);
               }
            }
            if (tabs.isEmpty()) {
               continue;
            }
            String slug = ModGroupDefs.nextSlug(out, anchor);
            newId = ModGroupDef.CUSTOM_PREFIX + slug;
            name = old.name() != null ? old.name() : defaultLabels.getOrDefault(anchor, anchor);
            oldKey = anchor;
         } else {
            String rawId = old.id();
            String normalized = ModGroupDef.normalizeId(rawId);
            if (normalized == null) {
               continue;
            }
            String slug = normalized.startsWith(ModGroupDef.CUSTOM_PREFIX)
                  ? normalized.substring(ModGroupDef.CUSTOM_PREFIX.length())
                  : normalized;
            List<String> namespaces = new ArrayList<>();
            for (String member : old.members()) {
               String ns = member.trim().toLowerCase(Locale.ROOT);
               if (!ns.isEmpty() && !namespaces.contains(ns)) {
                  namespaces.add(ns);
               }
            }
            for (String ns : namespaces) {
               List<String> found = byNamespace.get(ns);
               if (found != null) {
                  tabs.addAll(found);
               }
            }
            String unique = ModGroupDefs.nextSlug(out, slug);
            newId = ModGroupDef.CUSTOM_PREFIX + unique;
            name = old.name() != null ? old.name() : slug;
            oldKey = ModGroupDef.CUSTOM_PREFIX + slug;
         }
         out.add(new ModGroupDef(newId, name, tabs));
         remap.put(oldKey, newId);
         remap.put(newId, newId);
      }
      definitions = ModGroupDefs.normalize(out);
      legacy = null;
      clearSessionHistory();
      markDirty();
      if (!remap.isEmpty()) {
         List<String> stored = CreativeConfig.modOrder();
         List<String> next = new ArrayList<>(stored.size());
         for (String id : stored) {
            next.add(remap.getOrDefault(id, id));
         }
         CreativeConfig.remapModOrder(next);
      }
   }

   public static List<ModGroupDef> defs() {
      ensureLoaded();
      return definitions;
   }

   public static Map<String, Set<String>> aliases() {
      ensureLoaded();
      Map<String, Set<String>> cached = aliasCache;
      if (cached == null) {
         cached = ModGroupDefs.aliases(definitions);
         aliasCache = cached;
      }
      return cached;
   }

   public static Set<String> namesFor(String namespace) {
      Set<String> names = aliases().get(namespace);
      return names == null ? Set.of() : names;
   }

   /** Creates a custom group and returns its key; the group is appended to the definitions. */
   public static String createGroup(@Nullable String name, List<String> tabs) {
      ensureLoaded();
      String display = name == null || name.trim().isEmpty() ? "Group" : name.trim();
      String slug = ModGroupDefs.nextSlug(definitions, display);
      commit(ModGroupDefs.createGroup(definitions, display, tabs));
      return ModGroupDef.CUSTOM_PREFIX + slug;
   }

   public static List<ModGroupDef> rename(String key, @Nullable String name) {
      return commit(ModGroupDefs.rename(defs(), key, name));
   }

   public static List<ModGroupDef> removeTab(String key, String tabId) {
      return commit(ModGroupDefs.removeTab(defs(), key, tabId));
   }

   public static List<ModGroupDef> reorderTab(String key, String tabId, @Nullable String beforeTabId) {
      return commit(ModGroupDefs.reorderTab(defs(), key, tabId, beforeTabId));
   }

   public static List<ModGroupDef> moveTabs(
         List<String> movingTabs,
         String targetGroupId,
         @Nullable String targetTabId,
         boolean after,
         List<String> targetExistingTabs) {
      return commit(ModGroupDefs.moveTabs(defs(), movingTabs, targetGroupId, targetTabId, after, targetExistingTabs));
   }

   public static List<ModGroupDef> deleteGroup(String key) {
      return commit(ModGroupDefs.deleteGroup(defs(), key));
   }

   /** Clears explicit tab membership of a default group while keeping its name override. */
   public static List<ModGroupDef> resetGroup(String key) {
      return commit(ModGroupDefs.resetGroup(defs(), key));
   }

   /** Removes a default group's name override, keeping its explicit tab membership. */
   public static List<ModGroupDef> revertName(String key) {
      return commit(ModGroupDefs.revertName(defs(), key));
   }

   /**
    * Stores the flat group order. Inside a management-panel session the previous state is
    * recorded so the order change can be undone together with all other panel edits.
    */
   public static boolean storeModOrder(List<String> order) {
      ensureLoaded();
      List<String> next = ModOrder.normalize(order);
      if (next.equals(CreativeConfig.modOrder())) {
         return false;
      }
      recordUndo();
      CreativeConfig.storeModOrder(next);
      return true;
   }

   /** Resets the flat group order; records the previous state in an active panel session. */
   public static boolean resetModOrder() {
      ensureLoaded();
      if (CreativeConfig.modOrder().isEmpty()) {
         return false;
      }
      recordUndo();
      CreativeConfig.resetModOrder();
      return true;
   }

   public static boolean canResetGroupTabOrder(
         String key, @Nullable List<String> groupTabIds, @Nullable List<String> registryTabOrder) {
      ensureLoaded();
      return ModTabOrderReset.canResetGroup(definitions, key, groupTabIds, registryTabOrder, CreativeConfig.stored());
   }

   /** Resets one group's tab order; returns true when anything changed. */
   public static boolean resetGroupTabOrder(
         String key, @Nullable List<String> groupTabIds, @Nullable List<String> registryTabOrder) {
      ensureLoaded();
      ModTabOrderReset.Plan plan = ModTabOrderReset.resetGroup(
            definitions, key, groupTabIds, registryTabOrder, CreativeConfig.stored());
      return commit(plan.defs(), plan.tabOrder());
   }

   public static boolean canResetAllTabOrder(@Nullable List<String> registryTabOrder) {
      ensureLoaded();
      return ModTabOrderReset.canResetAll(definitions, registryTabOrder, CreativeConfig.stored());
   }

   /** Resets every tab order; returns true when anything changed. */
   public static boolean resetAllTabOrder(@Nullable List<String> registryTabOrder) {
      ensureLoaded();
      ModTabOrderReset.Plan plan = ModTabOrderReset.resetAll(definitions, registryTabOrder);
      return commit(plan.defs(), plan.tabOrder());
   }

   public static boolean canUndo() {
      ensureLoaded();
      return session != null && session.canUndo();
   }

   public static boolean undo() {
      ensureLoaded();
      if (session == null) {
         return false;
      }
      CreativeEditHistory.Snapshot snapshot = session.undo();
      if (snapshot == null) {
         return false;
      }
      definitions = snapshot.defs();
      CreativeConfig.store(snapshot.tabOrder());
      CreativeConfig.storeModOrder(snapshot.modOrder());
      markDirty();
      return true;
   }

   /** Starts a fresh undo history owned by one open management panel. */
   public static void beginUndoSession() {
      ensureLoaded();
      session = new CreativeEditHistory();
   }

   /** Ends the management-panel session; later edits outside the panel are not undoable here. */
   public static void endUndoSession() {
      session = null;
   }

   private static List<ModGroupDef> commit(List<ModGroupDef> next) {
      ensureLoaded();
      List<ModGroupDef> normalized = ModGroupDefs.normalize(next);
      if (normalized.equals(definitions)) {
         return definitions;
      }
      recordUndo();
      definitions = normalized;
      markDirty();
      return definitions;
   }

   /**
    * Commits a tab-order reset together with its group-definition changes. Both edits share one
    * undo entry; a snapshot without a tab-order delta leaves the tab order untouched on undo.
    */
   private static boolean commit(List<ModGroupDef> nextDefs, List<String> nextTabOrder) {
      ensureLoaded();
      List<ModGroupDef> normalized = ModGroupDefs.normalize(nextDefs);
      List<String> order = ModOrder.normalize(nextTabOrder);
      boolean defsChanged = !normalized.equals(definitions);
      List<String> storedOrder = CreativeConfig.stored();
      boolean orderChanged = !order.equals(storedOrder);
      if (!defsChanged && !orderChanged) {
         return false;
      }
      recordUndo();
      if (orderChanged) {
         CreativeConfig.store(order);
      }
      if (defsChanged) {
         definitions = normalized;
         markDirty();
      }
      return true;
   }

   /**
    * Commits a whole management-panel draft in one step: group definitions, global tab order and
    * group/mod order. The whole combination shares a single undo entry.
    */
   public static boolean restoreDraft(
         @Nullable List<ModGroupDef> nextDefs,
         @Nullable List<String> nextTabOrder,
         @Nullable List<String> nextModOrder) {
      ensureLoaded();
      List<ModGroupDef> normalized = ModGroupDefs.normalize(nextDefs);
      List<String> order = ModOrder.normalize(nextTabOrder);
      List<String> mods = ModOrder.normalize(nextModOrder);
      boolean defsChanged = !normalized.equals(definitions);
      boolean orderChanged = !order.equals(CreativeConfig.stored());
      boolean modChanged = !mods.equals(CreativeConfig.modOrder());
      if (!defsChanged && !orderChanged && !modChanged) {
         return false;
      }
      recordUndo();
      if (orderChanged) {
         CreativeConfig.store(order);
      }
      if (modChanged) {
         CreativeConfig.storeModOrder(mods);
      }
      if (defsChanged) {
         definitions = normalized;
      }
      markDirty();
      return true;
   }

   /** Writes pending group changes immediately; called on panel/screen close, logout and reload. */
   public static void flush() {
      if (editGeneration > persistedGeneration) {
         save();
      }
      ConfigWriter.awaitIdle();
   }

   /** Debounces group-file writes so rapid edits and undo operations share one write. */
   public static void tick() {
      if (editGeneration <= persistedGeneration) {
         dirtyTicks = 0;
         return;
      }
      if (++dirtyTicks >= SAVE_DELAY_TICKS) {
         dirtyTicks = 0;
         save();
      }
   }

   private static void markDirty() {
      editGeneration++;
      dirtyTicks = 0;
      aliasCache = null;
      SearchEngine.invalidateModNames();
   }

   private static void recordUndo() {
      if (session != null) {
         session.record(new CreativeEditHistory.Snapshot(
               definitions, CreativeConfig.stored(), CreativeConfig.modOrder()));
      }
   }

   private static void clearSessionHistory() {
      if (session != null) {
         session.clear();
      }
   }

   private static void save() {
      long generation = editGeneration;
      JsonObject root = new JsonObject();
      root.addProperty("schema", SCHEMA);
      JsonArray groups = new JsonArray();
      for (ModGroupDef def : definitions) {
         JsonObject obj = new JsonObject();
         obj.addProperty("id", def.id());
         if (def.name() != null) {
            obj.addProperty("name", def.name());
         }
         JsonArray tabs = new JsonArray();
         def.tabs().forEach(tabs::add);
         obj.add("tabs", tabs);
         groups.add(obj);
      }
      root.add("groups", groups);
      String json = GSON.toJson(root);
      ConfigWriter.submit(FILE, json, (ok, error) -> {
         if (ok) {
            if (generation > persistedGeneration) {
               persistedGeneration = generation;
            }
         } else {
            ModContext.LOGGER.warn("Could not write {}", FILE, error);
         }
      });
   }

   private static void ensureLoaded() {
      if (!loaded) {
         load();
      }
   }
}
