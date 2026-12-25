package dev.timeyea.creativeinv.menu.client.creative.search;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * Entry point for creative search: parses the query with JEI-style syntax and evaluates it
 * against a cached {@link SearchCorpus}. The most recent (tab contents, query) pair is
 * memoized so repeated ticks cost a list identity check on the caller side.
 */
public final class SearchEngine {
   private static final Logger LOGGER = LogManager.getLogger("creativeinv/search");
   private static final boolean DEBUG = debugEnabled();
   @Nullable
   private static Collection<ItemStack> cachedSource;
   @Nullable
   private static SearchCorpus cachedCorpus;
   @Nullable
   private static String cachedQuery;
   @Nullable
   private static List<ItemStack> cachedResult;

   private SearchEngine() {
   }

   private static boolean debugEnabled() {
      String property = System.getProperty("creativeinv.search.debug");
      if (property != null) {
         return !property.equalsIgnoreCase("false") && !property.equals("0");
      }

      String env = System.getenv("CREATIVEINV_SEARCH_DEBUG");
      return env != null && (env.equalsIgnoreCase("true") || env.equals("1"));
   }

   /**
    * Returns the items of {@code source} matching {@code rawQuery}; an empty query returns
    * everything. The returned list is immutable and may be cached across calls.
    */
   public static List<ItemStack> filter(Collection<ItemStack> source, String rawQuery) {
      if (source == null) {
         return List.of();
      }

      String normalized = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
      if (source == cachedSource && cachedCorpus != null && cachedResult != null && normalized.equals(cachedQuery)) {
         return cachedResult;
      }

      long start = System.nanoTime();
      boolean rebuilt = false;
      if (source != cachedSource || cachedCorpus == null) {
         long buildStart = System.nanoTime();
         List<ItemStack> snapshot = new ArrayList<>(source.size());
         snapshot.addAll(source);
         cachedCorpus = new SearchCorpus(snapshot);
         cachedSource = source;
         cachedQuery = null;
         cachedResult = null;
         rebuilt = true;
         if (DEBUG) {
            LOGGER.info("[creativeinv/search] corpus built: {} items, {} ms", snapshot.size(), millis(buildStart));
         }
      }

      SearchCorpus corpus = cachedCorpus;
      List<SearchQuery.Group> groups = SearchQuery.parse(normalized);
      List<ItemStack> result;
      if (groups.isEmpty()) {
         result = List.copyOf(corpus.items());
      } else {
         BitSet matched = new BitSet(corpus.size());
         for (SearchQuery.Group group : groups) {
            BitSet hit = evaluate(group, corpus);
            if (!hit.isEmpty()) {
               matched.or(hit);
            }
         }

         List<ItemStack> out = new ArrayList<>(matched.cardinality());
         for (int i = matched.nextSetBit(0); i >= 0; i = matched.nextSetBit(i + 1)) {
            out.add(corpus.item(i));
         }

         result = List.copyOf(out);
      }

      cachedQuery = normalized;
      cachedResult = result;
      if (DEBUG) {
         LOGGER.info(
            "[creativeinv/search] query '{}' -> {} items, {} ms{}",
            rawQuery,
            result.size(),
            millis(start),
            rebuilt ? " (corpus rebuilt)" : ""
         );
      }

      return result;
   }

   private static BitSet evaluate(SearchQuery.Group group, SearchCorpus corpus) {
      BitSet result = null;
      for (SearchQuery.Term term : group.positive()) {
         BitSet hit = corpus.match(term);
         if (result == null) {
            result = hit;
         } else {
            result.and(hit);
         }

         if (result.isEmpty()) {
            break;
         }
      }

      if (result == null) {
         result = new BitSet(corpus.size());
         result.set(0, corpus.size());
      }

      if (!result.isEmpty()) {
         for (SearchQuery.Term term : group.negative()) {
            result.andNot(corpus.match(term));
            if (result.isEmpty()) {
               break;
            }
         }
      }

      return result;
   }

   private static double millis(long startNanos) {
      return (System.nanoTime() - startNanos) / 1_000_000.0;
   }
}
