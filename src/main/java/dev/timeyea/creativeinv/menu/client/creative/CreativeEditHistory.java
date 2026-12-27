package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Bounded undo history for one open group-management panel. The history is deliberately kept
 * outside the config classes so that a panel session can be started and discarded without
 * touching the persisted undo state. A snapshot captures every editable part of the panel:
 * group definitions, the legacy tab order and the flat group order.
 */
public final class CreativeEditHistory {
   public static final int MAX_UNDO = 20;

   public record Snapshot(List<ModGroupDef> defs, List<String> tabOrder, List<String> modOrder) {
      public Snapshot {
         defs = List.copyOf(defs);
         tabOrder = ModOrder.normalize(tabOrder);
         modOrder = ModOrder.normalize(modOrder);
      }
   }

   private final Deque<Snapshot> stack = new ArrayDeque<>();

   public void record(Snapshot snapshot) {
      this.stack.push(snapshot);
      while (this.stack.size() > MAX_UNDO) {
         this.stack.removeLast();
      }
   }

   public boolean canUndo() {
      return !this.stack.isEmpty();
   }

   public @Nullable Snapshot undo() {
      return this.stack.poll();
   }

   public void clear() {
      this.stack.clear();
   }

   public int size() {
      return this.stack.size();
   }
}
