package dev.timeyea.creativeinv.menu.client.creative.search;

import dev.timeyea.creativeinv.core.Perf;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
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
    @Nullable
    private static List<ItemStack> cachedEmptyResult;
   /** True while the cached query still needs the full tooltip index to finish. */
   private static boolean cachedTooltipQuery;
   private static boolean cachedNeedNames;
   private static boolean cachedNeedMods;
   private static boolean cachedNeedTags;
   private static long cachedSourceSignature;
   private static int generation;
   private static final long INDEX_BUDGET_NANOS = 5_000_000L;
   private static final long TOOLTIP_BUDGET_NANOS = 5_000_000L;
   private static final int TOOLTIP_SCOPE_LIMIT = 512;
   private static boolean evaluateNeedsTooltipIndex;

   private SearchEngine() {
   }

   /**
    * Warms up the pinyin backend (jecharacters dictionary or ICU transliterator) on a
    * background daemon thread during mod startup, so the first search keystroke does not
    * stall the render thread while the backend loads.
    */
   public static void prewarm() {
      Thread thread = new Thread(Pinyin::prewarm, "creativeinv-search-prewarm");
      thread.setDaemon(true);
      thread.setPriority(Math.max(Thread.MIN_PRIORITY, Thread.NORM_PRIORITY - 1));
      thread.start();
   }

    /** Drops cached corpora and results; call after resource reloads or leaving a world. */
   public static void invalidate() {
       cachedSource = null;
       cachedCorpus = null;
        cachedQuery = null;
        cachedResult = null;
        cachedEmptyResult = null;
        cachedTooltipQuery = false;
        cachedNeedNames = false;
        cachedNeedMods = false;
        cachedNeedTags = false;
        cachedSourceSignature = 0L;
        generation++;
    }

    /**
     * Drops only the cached mod-key buckets after a group rename or alias change. Item names,
     * pinyin and tag indexes stay valid, so the next query does not rebuild them.
     */
    public static void invalidateModNames() {
       if (cachedCorpus != null) {
          cachedCorpus.reindexMods();
          cachedQuery = null;
          cachedResult = null;
          cachedNeedMods = false;
       }
       generation++;
    }

   /** Increments whenever {@link #invalidate()} drops the cache. */
   public static int generation() {
      return generation;
   }

   /** True while the cached query still needs more tooltip-index work. */
    public static boolean hasPendingWork() {
       return cachedCorpus != null && needsMoreWork(cachedCorpus);
    }

    private static boolean needsMoreWork(SearchCorpus corpus) {
       return (cachedNeedNames && !corpus.namesComplete())
             || (cachedNeedMods && !corpus.modsComplete())
             || (cachedNeedTags && !corpus.tagsComplete())
             || (cachedTooltipQuery && !corpus.tooltipsComplete());
    }

   /** Advances the cached query's lazy tooltip/keyword index without re-evaluating results. */
   public static void advance() {
      SearchCorpus corpus = cachedCorpus;
       if (corpus == null) {
          return;
       }
       if ((cachedNeedNames && !corpus.namesComplete())
             || (cachedNeedMods && !corpus.modsComplete())
             || (cachedNeedTags && !corpus.tagsComplete())) {
          corpus.advanceIndex(cachedNeedNames, cachedNeedMods, cachedNeedTags, INDEX_BUDGET_NANOS);
       }
      if (cachedTooltipQuery && !corpus.tooltipsComplete()) {
         corpus.advanceTooltips(TOOLTIP_BUDGET_NANOS);
      }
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
      if (source == cachedSource && cachedCorpus == null && cachedEmptyResult != null) {
         // The empty-query fast path cached the source identity/signature without a corpus.
         return signature(source) != cachedSourceSignature;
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
      if (env != null && (env.equalsIgnoreCase("true") || env.equals("1"))) {
         return true;
      }
      return Perf.enabled();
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
      if (normalized.isEmpty()) {
         if (source == cachedSource && cachedEmptyResult != null) {
            return cachedEmptyResult;
         }

         long start = System.nanoTime();
         List<ItemStack> snapshot = new ArrayList<>(source.size());
         snapshot.addAll(source);
         List<ItemStack> result = Collections.unmodifiableList(snapshot);
         if (source != cachedSource || cachedCorpus == null) {
            cachedCorpus = null;
            cachedSource = source;
            cachedSourceSignature = signature(source);
            cachedQuery = null;
            cachedResult = null;
            cachedTooltipQuery = false;
            cachedNeedNames = false;
            cachedNeedMods = false;
            cachedNeedTags = false;
         }
         cachedEmptyResult = result;
         if (DEBUG) {
            LOGGER.info(
               "[creativeinv/search] empty query -> {} items, {} ms",
               result.size(),
               millis(start)
            );
         }
         return result;
      }

      List<SearchQuery.Group> groups = SearchQuery.parse(normalized);
      boolean tooltipQuery = SearchQuery.hasTooltipTerm(groups);
      boolean needNames = SearchQuery.usesPrefix(groups, '\0');
      boolean needMods = SearchQuery.usesPrefix(groups, '@');
      boolean needTags = SearchQuery.usesPrefix(groups, '#');
      if (source == cachedSource
         && cachedCorpus != null
         && cachedResult != null
         && normalized.equals(cachedQuery)
         && !needsMoreWork(cachedCorpus)) {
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
         cachedEmptyResult = null;
         cachedQuery = null;
         cachedResult = null;
         cachedTooltipQuery = false;
         cachedNeedNames = false;
         cachedNeedMods = false;
         cachedNeedTags = false;
         rebuilt = true;
         if (DEBUG) {
            LOGGER.info("[creativeinv/search] corpus built: {} items, {} ms", snapshot.size(), millis(buildStart));
         }
      }

      SearchCorpus corpus = cachedCorpus;
      if ((needNames && !corpus.namesComplete())
            || (needMods && !corpus.modsComplete())
            || (needTags && !corpus.tagsComplete())) {
         corpus.advanceIndex(needNames, needMods, needTags, INDEX_BUDGET_NANOS);
      }
      if (tooltipQuery && !hasNonTooltipPositive(groups) && !corpus.tooltipsComplete()) {
         corpus.advanceTooltips(TOOLTIP_BUDGET_NANOS);
      }

      evaluateNeedsTooltipIndex = false;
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
      cachedTooltipQuery = tooltipQuery && evaluateNeedsTooltipIndex;
      cachedNeedNames = needNames;
      cachedNeedMods = needMods;
      cachedNeedTags = needTags;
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
      List<SearchQuery.Term> tooltipTerms = null;
      for (SearchQuery.Term term : group.positive()) {
         if (term.prefix() == '$') {
            if (tooltipTerms == null) {
               tooltipTerms = new ArrayList<>();
            }
            tooltipTerms.add(term);
            continue;
         }
         BitSet hit = corpus.match(term);
         if (result == null) {
            result = hit;
         } else {
            result.and(hit);
         }

         if (result.isEmpty()) {
            return result;
         }
      }
      if (tooltipTerms != null) {
         for (SearchQuery.Term term : tooltipTerms) {
            BitSet hit;
            if (result != null && result.cardinality() <= TOOLTIP_SCOPE_LIMIT) {
               hit = corpus.matchTooltipScoped(term.text(), result);
            } else {
               evaluateNeedsTooltipIndex = true;
               hit = corpus.matchTooltip(term.text());
            }
            if (result == null) {
               result = hit;
            } else {
               result.and(hit);
            }
            if (result.isEmpty()) {
               return result;
            }
         }
      }

      if (result == null) {
         result = new BitSet(corpus.size());
         result.set(0, corpus.size());
      }

      if (!result.isEmpty()) {
         for (SearchQuery.Term term : group.negative()) {
            BitSet hit;
            if (term.prefix() == '$') {
               if (result.cardinality() <= TOOLTIP_SCOPE_LIMIT) {
                  hit = corpus.matchTooltipScoped(term.text(), result);
               } else {
                  evaluateNeedsTooltipIndex = true;
                  hit = corpus.matchTooltip(term.text());
               }
            } else {
               hit = corpus.match(term);
            }
            result.andNot(hit);
            if (result.isEmpty()) {
               break;
            }
         }
      }

      return result;
   }

   private static boolean hasNonTooltipPositive(List<SearchQuery.Group> groups) {
      for (SearchQuery.Group group : groups) {
         for (SearchQuery.Term term : group.positive()) {
            if (term.prefix() != '$') {
               return true;
            }
         }
      }
      return false;
   }

   private static double millis(long startNanos) {
      return (System.nanoTime() - startNanos) / 1_000_000.0;
   }
}
