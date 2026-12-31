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
   private static boolean cachedTooltipQuery;
   private static boolean cachedIndexQuery;
   private static long cachedSourceSignature;
   private static int generation;
   private static final long INDEX_BUDGET_NANOS = 2_000_000L;
   private static final long TOOLTIP_BUDGET_NANOS = 2_000_000L;

   private SearchEngine() {
   }

    /** Drops cached corpora and results; call after resource reloads or leaving a world. */
   public static void invalidate() {
       cachedSource = null;
       cachedCorpus = null;
        cachedQuery = null;
        cachedResult = null;
        cachedTooltipQuery = false;
        cachedIndexQuery = false;
        cachedSourceSignature = 0L;
        generation++;
   }

   /** Increments whenever {@link #invalidate()} drops the cache. */
   public static int generation() {
      return generation;
   }

   /** True while the cached query still needs more tooltip-index work. */
   public static boolean hasPendingWork() {
      return cachedCorpus != null
         && ((cachedTooltipQuery && !cachedCorpus.tooltipsComplete())
               || (cachedIndexQuery && !cachedCorpus.indexComplete()));
   }

   /**
    * Cheap guard for mods that mutate a tab's search collection in place: compares a
    * size/identity signature against the cached corpus source. Call it periodically, not
    * on every frame; {@link #invalidate()} forces the next filter to rebuild.
    */
   public static boolean sourceContentChanged(Collection<ItemStack> source) {
      if (source == null) {
         return cachedSource != null;
      }
      if (source != cachedSource || cachedCorpus == null) {
         return true;
      }
      return signature(source) != cachedSourceSignature;
   }

   private static long signature(Collection<ItemStack> source) {
      long hash = 0xcbf29ce484222325L;
      hash = (hash ^ source.size()) * 0x100000001b3L;
      for (ItemStack stack : source) {
         hash ^= System.identityHashCode(stack);
         hash *= 0x100000001b3L;
         if (stack != null) {
            hash ^= System.identityHashCode(stack.getItem());
            hash *= 0x100000001b3L;
         }
      }
      return hash;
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
      List<SearchQuery.Group> groups = SearchQuery.parse(normalized);
      boolean tooltipQuery = SearchQuery.hasTooltipTerm(groups);
      boolean indexQuery = SearchQuery.needsIndex(groups);
      if (source == cachedSource
         && cachedCorpus != null
         && cachedResult != null
         && normalized.equals(cachedQuery)
         && !(tooltipQuery && !cachedCorpus.tooltipsComplete())
         && !(indexQuery && !cachedCorpus.indexComplete())) {
         return cachedResult;
      }

      long start = System.nanoTime();
      boolean rebuilt = false;
      if (source != cachedSource || cachedCorpus == null) {
         long buildStart = System.nanoTime();
         long signature = signature(source);
         List<ItemStack> snapshot = new ArrayList<>(source.size());
         snapshot.addAll(source);
         cachedCorpus = new SearchCorpus(snapshot);
         cachedSource = source;
         cachedSourceSignature = signature;
         cachedQuery = null;
         cachedResult = null;
         cachedTooltipQuery = false;
         cachedIndexQuery = false;
         rebuilt = true;
         if (DEBUG) {
            LOGGER.info("[creativeinv/search] corpus built: {} items, {} ms", snapshot.size(), millis(buildStart));
         }
      }

      SearchCorpus corpus = cachedCorpus;
      if (indexQuery && !corpus.indexComplete()) {
         corpus.advanceIndex(INDEX_BUDGET_NANOS);
      }
      if (tooltipQuery && !corpus.tooltipsComplete()) {
         corpus.advanceTooltips(TOOLTIP_BUDGET_NANOS);
      }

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
      cachedTooltipQuery = tooltipQuery;
      cachedIndexQuery = indexQuery;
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
