package dev.timeyea.creativeinv.menu.client.creative.search;

import java.util.LinkedList;

/**
 * Session-only search history, modelled on JEI 15.75.0's
 * {@code mezz.jei.common.util.TextHistory}: a bounded list of the 100 most recent
 * non-empty queries. Navigation state (index and draft) lives in the caller, so
 * browsing never writes in-progress text into the history.
 */
public final class SearchHistory {
   private static final int MAX_HISTORY = 100;
   private static final LinkedList<String> HISTORY = new LinkedList<>();

   private SearchHistory() {
   }

   public static void add(String text) {
      if (text == null || text.isEmpty()) {
         return;
      }

      HISTORY.removeIf(entry -> entry.equalsIgnoreCase(text));
      HISTORY.add(text);
      while (HISTORY.size() > MAX_HISTORY) {
         HISTORY.removeFirst();
      }
   }

   public static int size() {
      return HISTORY.size();
   }

   public static String get(int index) {
      if (HISTORY.isEmpty()) {
         return "";
      }
      return HISTORY.get(Math.max(0, Math.min(index, HISTORY.size() - 1)));
   }
}
