package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Pure geometry for reordering tabs inside one sidebar group. The list does not reflow while
 * dragging: this class only answers where the insertion line belongs and whether dropping there
 * would change the order. It mirrors the management panel's drop indicator behaviour.
 */
public final class ModSidebarDrag {
   private ModSidebarDrag() {
   }

   public record Row(@Nullable String groupId, @Nullable String tabId, int height) {
   }

   public record Drop(@Nullable String beforeTabId, int contentLineY, boolean changed) {
      static Drop none() {
         return new Drop(null, -1, false);
      }
   }

   /**
    * @param rows the sidebar rows in display order, with heights
    * @param groupId the carried tab's group
    * @param carriedTabId the carried tab id
    * @param groupOrder ids of the movable tabs in that group, in their current order
    * @param pointerContentY pointer y relative to the top of the list content (scroll included)
    */
   public static Drop locate(
         List<Row> rows, String groupId, String carriedTabId, List<String> groupOrder, int pointerContentY) {
      if (rows.isEmpty() || !groupOrder.contains(carriedTabId)) {
         return Drop.none();
      }
      String before = null;
      int lineY = -1;
      int lastBottom = -1;
      int y = 0;
      for (Row row : rows) {
         int h = Math.max(0, row.height());
         String tabId = row.tabId();
         if (tabId != null && groupId.equals(row.groupId()) && groupOrder.contains(tabId) && !tabId.equals(carriedTabId)) {
            if (before == null && pointerContentY < y + h / 2) {
               before = tabId;
               lineY = y;
            }
            lastBottom = y + h;
         }
         y += h;
      }
      if (lastBottom < 0) {
         return Drop.none();
      }
      if (before == null) {
         lineY = lastBottom;
      }
      if (!changes(groupOrder, carriedTabId, before)) {
         return Drop.none();
      }
      return new Drop(before, lineY, true);
   }

   static boolean changes(List<String> groupOrder, String carriedTabId, @Nullable String beforeTabId) {
      if (!groupOrder.contains(carriedTabId)) {
         return false;
      }
      List<String> next = new ArrayList<>(groupOrder.size());
      for (String id : groupOrder) {
         if (!id.equals(carriedTabId)) {
            next.add(id);
         }
      }
      if (beforeTabId == null) {
         next.add(carriedTabId);
      } else {
         int at = next.indexOf(beforeTabId);
         if (at < 0) {
            return false;
         }
         next.add(at, carriedTabId);
      }
      return !next.equals(groupOrder);
   }
}
