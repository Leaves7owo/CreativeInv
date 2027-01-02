package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * In-memory editing session for the group-management UI. Every mutation stays inside this draft;
 * nothing touches {@link CreativeGroupsConfig} or {@link CreativeConfig} until
 * {@link #commitAll()} runs when the management panel closes. The draft also keeps a small undo
 * stack so the panel's Undo button works without writing intermediate states to disk.
 */
public final class ModGroupDraft {
   private record State(List<ModGroupDef> defs, List<String> tabOrder, List<String> modOrder) {
   }

   private static final int MAX_UNDO = 64;
   private final Deque<State> undo = new ArrayDeque<>();
   private final State original;
   private List<ModGroupDef> defs;
   private List<String> tabOrder;
   private List<String> modOrder;

   public ModGroupDraft(
         @Nullable List<ModGroupDef> defs,
         @Nullable List<String> tabOrder,
         @Nullable List<String> modOrder) {
      this.defs = ModGroupDefs.normalize(defs);
      this.tabOrder = ModOrder.normalize(tabOrder);
      this.modOrder = ModOrder.normalize(modOrder);
      this.original = this.state();
   }

   /** Captures the current configuration as a fresh draft. */
   public static ModGroupDraft capture() {
      return new ModGroupDraft(CreativeGroupsConfig.defs(), CreativeConfig.stored(), CreativeConfig.modOrder());
   }

   private State state() {
      return new State(this.defs, this.tabOrder, this.modOrder);
   }

   private void pushUndo() {
      if (this.undo.size() >= MAX_UNDO) {
         this.undo.removeLast();
      }
      this.undo.push(this.state());
   }

   public List<ModGroupDef> defs() {
      return this.defs;
   }

   public List<String> tabOrder() {
      return this.tabOrder;
   }

   public List<String> modOrder() {
      return this.modOrder;
   }

   public @Nullable ModGroupDef find(@Nullable String key) {
      return ModGroupDefs.find(this.defs, key);
   }

   public boolean dirty() {
      return !this.defs.equals(this.original.defs())
            || !this.tabOrder.equals(this.original.tabOrder())
            || !this.modOrder.equals(this.original.modOrder());
   }

   /**
    * Counts what changed relative to the state this draft was captured from. Every touched group
    * (created, deleted, renamed, membership or member order changed) counts once; the two order
    * lists count the entries whose relative order changed.
    */
   public int changeCount() {
      int count = 0;
      Map<String, ModGroupDef> before = new LinkedHashMap<>();
      for (ModGroupDef def : this.original.defs()) {
         before.put(def.id(), def);
      }
      Map<String, ModGroupDef> after = new LinkedHashMap<>();
      for (ModGroupDef def : this.defs) {
         after.put(def.id(), def);
      }
      Set<String> ids = new LinkedHashSet<>(before.keySet());
      ids.addAll(after.keySet());
      for (String id : ids) {
         if (!Objects.equals(before.get(id), after.get(id))) {
            count++;
         }
      }
      count += orderChanges(this.original.tabOrder(), this.tabOrder);
      count += orderChanges(this.original.modOrder(), this.modOrder);
      return count;
   }

   /**
    * Entries of the longer list that are not part of the longest common subsequence of the two
    * lists, i.e. the number of moves/additions/removals needed to turn one order into the other.
    */
   private static int orderChanges(List<String> before, List<String> after) {
      if (before.equals(after)) {
         return 0;
      }
      int n = before.size();
      int m = after.size();
      int[] previous = new int[m + 1];
      int[] current = new int[m + 1];
      for (int i = 1; i <= n; i++) {
         String a = before.get(i - 1);
         for (int j = 1; j <= m; j++) {
            if (a.equals(after.get(j - 1))) {
               current[j] = previous[j - 1] + 1;
            } else {
               current[j] = Math.max(previous[j], current[j - 1]);
            }
         }
         System.arraycopy(current, 0, previous, 0, m + 1);
      }
      return Math.max(n, m) - previous[m];
   }

   public boolean canUndo() {
      return !this.undo.isEmpty();
   }

   public boolean undo() {
      if (this.undo.isEmpty()) {
         return false;
      }
      State previous = this.undo.pop();
      this.defs = previous.defs();
      this.tabOrder = previous.tabOrder();
      this.modOrder = previous.modOrder();
      return true;
   }

   private boolean adoptDefs(List<ModGroupDef> next) {
      List<ModGroupDef> normalized = ModGroupDefs.normalize(next);
      if (normalized.equals(this.defs)) {
         return false;
      }
      this.pushUndo();
      this.defs = normalized;
      return true;
   }

   private boolean adoptTabOrder(List<String> next) {
      List<String> normalized = ModOrder.normalize(next);
      if (normalized.equals(this.tabOrder)) {
         return false;
      }
      this.pushUndo();
      this.tabOrder = normalized;
      return true;
   }

   private boolean adoptModOrder(List<String> next) {
      List<String> normalized = ModOrder.normalize(next);
      if (normalized.equals(this.modOrder)) {
         return false;
      }
      this.pushUndo();
      this.modOrder = normalized;
      return true;
   }

   private boolean adoptPlan(ModTabOrderReset.Plan plan) {
      List<ModGroupDef> nextDefs = plan.defs();
      List<String> nextOrder = plan.tabOrder();
      boolean defsChanged = !nextDefs.equals(this.defs);
      boolean orderChanged = !nextOrder.equals(this.tabOrder);
      if (!defsChanged && !orderChanged) {
         return false;
      }
      this.pushUndo();
      this.defs = nextDefs;
      this.tabOrder = nextOrder;
      return true;
   }

   /**
    * Creates an independent draft starting from this draft's current state with no undo history.
    * Editors mutate the fork and only touch this draft through {@link #adopt(ModGroupDraft)} so a
    * cancelled editor discards everything and a finished editor costs one undo step.
    */
   public ModGroupDraft fork() {
      return new ModGroupDraft(this.defs, this.tabOrder, this.modOrder);
   }

   /** Merges another draft's state into this one as a single undoable step. */
   public boolean adopt(@Nullable ModGroupDraft other) {
      if (other == null) {
         return false;
      }
      List<ModGroupDef> nextDefs = ModGroupDefs.normalize(other.defs());
      List<String> nextTabOrder = ModOrder.normalize(other.tabOrder());
      List<String> nextModOrder = ModOrder.normalize(other.modOrder());
      if (nextDefs.equals(this.defs) && nextTabOrder.equals(this.tabOrder) && nextModOrder.equals(this.modOrder)) {
         return false;
      }
      this.pushUndo();
      this.defs = nextDefs;
      this.tabOrder = nextTabOrder;
      this.modOrder = nextModOrder;
      return true;
   }

   /** Creates a custom group from {@code tabs}; returns the new group's id. */
   public String createGroup(@Nullable String name, @Nullable List<String> tabs) {
      String display = name == null || name.trim().isEmpty() ? "Group" : name.trim();
      String key = ModGroupDef.CUSTOM_PREFIX + ModGroupDefs.nextSlug(this.defs, display);
      this.adoptDefs(ModGroupDefs.createGroup(this.defs, name, tabs));
      return key;
   }

   public boolean rename(@Nullable String key, @Nullable String name) {
      return this.adoptDefs(ModGroupDefs.rename(this.defs, key, name));
   }

   public boolean revertName(@Nullable String key) {
      return this.adoptDefs(ModGroupDefs.revertName(this.defs, key));
   }

   public boolean deleteGroup(@Nullable String key) {
      return this.adoptDefs(ModGroupDefs.deleteGroup(this.defs, key));
   }

   public boolean removeTab(@Nullable String key, @Nullable String tabId) {
      return this.adoptDefs(ModGroupDefs.removeTab(this.defs, key, tabId));
   }

   public boolean reorderTab(@Nullable String key, @Nullable String moved, @Nullable String before) {
      return this.adoptDefs(ModGroupDefs.reorderTab(this.defs, key, moved, before));
   }

   public boolean moveTabs(
         @Nullable List<String> moving,
         @Nullable String targetGroupId,
         @Nullable String targetTabId,
         boolean after,
         @Nullable List<String> targetExistingTabs) {
      return this.adoptDefs(ModGroupDefs.moveTabs(
            this.defs, moving, targetGroupId, targetTabId, after, targetExistingTabs));
   }

   public boolean resetGroup(@Nullable String key) {
      return this.adoptDefs(ModGroupDefs.resetGroup(this.defs, key));
   }

   public boolean canResetGroupTabs(
         @Nullable String groupId, @Nullable List<String> groupTabIds, @Nullable List<String> registryTabIds) {
      return ModTabOrderReset.canResetGroup(this.defs, groupId, groupTabIds, registryTabIds, this.tabOrder);
   }

   public boolean resetGroupTabs(
         @Nullable String groupId, @Nullable List<String> groupTabIds, @Nullable List<String> registryTabIds) {
      return this.adoptPlan(ModTabOrderReset.resetGroup(this.defs, groupId, groupTabIds, registryTabIds, this.tabOrder));
   }

   public boolean canResetAllTabs(@Nullable List<String> registryTabIds) {
      return ModTabOrderReset.canResetAll(this.defs, registryTabIds, this.tabOrder);
   }

   public boolean resetAllTabs(@Nullable List<String> registryTabIds) {
      return this.adoptPlan(ModTabOrderReset.resetAll(this.defs, registryTabIds));
   }

   public boolean setTabOrder(@Nullable List<String> order) {
      return this.adoptTabOrder(order == null ? List.of() : order);
   }

   public boolean setModOrder(@Nullable List<String> order) {
      return this.adoptModOrder(order == null ? List.of() : order);
   }

   public boolean resetModOrder() {
      return this.adoptModOrder(List.of());
   }

   /**
    * Writes the draft to the live configuration. Returns true when anything was actually written;
    * the caller is responsible for refreshing the screen after a commit.
    */
   public boolean commitAll() {
      if (!this.dirty()) {
         return false;
      }
      return CreativeGroupsConfig.restoreDraft(this.defs, this.tabOrder, this.modOrder);
   }
}
