package dev.timeyea.creativeinv.menu.client.creative.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearchHistoryTest {
   @BeforeEach
   void clear() throws Exception {
      Field field = SearchHistory.class.getDeclaredField("HISTORY");
      field.setAccessible(true);
      ((LinkedList<?>)field.get(null)).clear();
   }

   @Test
   void ignoresNullAndEmpty() {
      SearchHistory.add(null);
      SearchHistory.add("");
      assertEquals(0, SearchHistory.size());
   }

   @Test
   void deduplicatesAndKeepsNewestLast() {
      SearchHistory.add("a");
      SearchHistory.add("b");
      SearchHistory.add("a");
      assertEquals(2, SearchHistory.size());
      assertEquals("b", SearchHistory.get(0));
      assertEquals("a", SearchHistory.get(1));
   }

   @Test
   void capsAtHundredEntries() {
      for (int i = 0; i < 105; i++) {
         SearchHistory.add("q" + i);
      }

      assertEquals(100, SearchHistory.size());
      assertEquals("q5", SearchHistory.get(0));
      assertEquals("q104", SearchHistory.get(99));
   }

   @Test
   void deduplicatesIgnoringCase() {
      SearchHistory.add("Stone");
      SearchHistory.add("stone");
      assertEquals(1, SearchHistory.size());
      assertEquals("stone", SearchHistory.get(0));
   }

   @Test
   void getClampsOutOfRangeIndexes() {
      SearchHistory.add("a");
      assertEquals("a", SearchHistory.get(-1));
      assertEquals("a", SearchHistory.get(5));
   }
}
