package dev.timeyea.creativeinv.menu.client.creative.search;

import java.lang.reflect.Method;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;
import org.jetbrains.annotations.Nullable;

/**
 * Pinyin matching for item names, tooltips and mod names.
 *
 * <p>Just Enough Characters (jecharacters) is used when installed, through reflection so the mod
 * builds and runs without it. Without JEC, Minecraft's bundled ICU4J ({@code Han-Latin}
 * transliteration) provides a built-in fallback. The fallback is a whole-string matcher with
 * initial-letter, prefix and mixed Han/latin support (for example {@code 钻石镐} matches
 * {@code zuanshigao}, {@code zsg}, {@code zsgao} and {@code 钻石gao}).</p>
 */
final class Pinyin {
   private static final boolean JEC;
   @Nullable
   private static final Method SEARCHER;
   @Nullable
   private static final Method PUT;
   @Nullable
   private static final Method SEARCH;
   @Nullable
   private static final Method CONTAINS;
   private static final boolean ICU;
   private static volatile boolean jecBroken;

   static {
      Method searcher = null;
      Method put = null;
      Method search = null;
      Method contains = null;
      boolean ok = false;
      try {
         Class<?> match = Class.forName("me.towdium.jecharacters.utils.Match");
         searcher = match.getMethod("searcher");
         contains = match.getMethod("contains", String.class, CharSequence.class);
         Class<?> tree = Class.forName("dev.vfyjxf.phonin.search.TreeSearcher");
         put = tree.getMethod("put", String.class, Object.class);
         search = tree.getMethod("search", String.class);
         ok = true;
      } catch (Throwable ignored) {
         ok = false;
      }

      JEC = ok;
      SEARCHER = searcher;
      PUT = put;
      SEARCH = search;
      CONTAINS = contains;
      boolean icu = false;
      try {
         // Only probe for the class; touching Icu eagerly would start the Han-Latin
         // transliterator even when jecharacters is installed and working.
         Class.forName("com.ibm.icu.text.Transliterator", false, Pinyin.class.getClassLoader());
         icu = true;
      } catch (Throwable ignored) {
         icu = false;
      }

      ICU = icu;
   }

   private Pinyin() {
   }

   private static boolean jecOk() {
      return JEC && !jecBroken;
   }

   static boolean available() {
      return jecOk() || ICU;
   }

   /**
    * Loads the backend and runs a tiny query so the first real search on the render thread
    * does not pay for class loading, dictionary setup or the ICU transliterator future.
    */
   static void prewarm() {
      if (!available()) {
         return;
      }
      try {
         Object tree = newTreeSearcher();
         if (tree == null) {
            return;
         }
         put(tree, "钻石", 0);
         search(tree, "zs", 1, ignored -> {
         });
         contains("钻石剑", "zsj");
      } catch (Throwable ignored) {
      }
   }

   @Nullable
   static Object newTreeSearcher() {
      if (jecOk()) {
         try {
            return SEARCHER.invoke(null);
         } catch (Throwable t) {
            jecBroken = true;
         }
      }

      return ICU ? Icu.newTree() : null;
   }

   static void put(@Nullable Object tree, String text, Object value) {
      if (tree == null || text == null || text.isEmpty()) {
         return;
      }

      if (tree instanceof Icu.Tree icu) {
         icu.put(text, value);
         return;
      }

      if (!jecOk()) {
         return;
      }

      try {
         PUT.invoke(tree, text, value);
      } catch (Throwable t) {
         jecBroken = true;
      }
   }

   static void search(@Nullable Object tree, String query, int size, IntConsumer sink) {
      if (tree == null || query == null || query.isEmpty()) {
         return;
      }

      if (tree instanceof Icu.Tree icu) {
         icu.search(query, size, sink);
         return;
      }

      if (!jecOk()) {
         return;
      }

      try {
         List<?> hits = (List<?>)SEARCH.invoke(tree, query);
         for (Object hit : hits) {
            if (hit instanceof Integer index && index >= 0 && index < size) {
               sink.accept(index);
            }
         }
      } catch (Throwable t) {
         jecBroken = true;
      }
   }

   static boolean contains(String text, String query) {
      if (text == null || query == null || query.isEmpty()) {
         return false;
      }

      if (jecOk()) {
         try {
            return (Boolean)CONTAINS.invoke(null, text, query);
         } catch (Throwable t) {
            jecBroken = true;
         }
      }

      return ICU && Icu.contains(text, query);
   }

   /** ICU4J fallback; only loaded when {@code com.ibm.icu.text.Transliterator} exists. */
   private static final class Icu {
      private static final int PLAIN_LIMIT = 0x0250;
      private static final String[][] NO_UNITS = new String[0][];
      private static final Map<Integer, String[]> READINGS = new ConcurrentHashMap<>();
      private static final CompletableFuture<com.ibm.icu.text.Transliterator> HAN = CompletableFuture.supplyAsync(
         () -> com.ibm.icu.text.Transliterator.getInstance("Han-Latin")
      );

      private Icu() {
      }

      static boolean init() {
         return true;
      }

      static Icu.Tree newTree() {
         return new Tree();
      }

      static void prewarm() {
         try {
            HAN.join();
         } catch (Throwable ignored) {
         }
      }

      static boolean contains(String text, String query) {
         String literal = query.toLowerCase(Locale.ROOT);
         String lower = text.toLowerCase(Locale.ROOT);
         if (lower.contains(literal)) {
            return true;
         }

         if (isPlain(literal)) {
            return false;
         }

         String input = normalize(literal);
         if (input.isEmpty()) {
            return false;
         }

         return matches(lower, input);
      }

      private static boolean isPlain(String literal) {
         return literal.codePoints().noneMatch(c -> Character.isLetter(c) && c < PLAIN_LIMIT);
      }

      private static boolean matches(String lower, String input) {
         String[][] units = tokenize(lower);
         return units.length > 0 && match(units, input);
      }

      private static boolean matchesUnits(String[][] units, String input) {
         return units.length > 0 && match(units, input);
      }

      private static String[][] tokenize(String lower) {
         if (lower.codePoints().noneMatch(Icu::isHan)) {
            return NO_UNITS;
         }

         String normalized = normalize(lower);
         int[] cps = normalized.codePoints().toArray();
         String[][] units = new String[cps.length][];
         for (int i = 0; i < cps.length; i++) {
            units[i] = readingsOf(cps[i]);
         }

         return units;
      }

      private static boolean isHan(int codePoint) {
         return Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN;
      }

      private static String[] readingsOf(int codePoint) {
         return READINGS.computeIfAbsent(codePoint, Icu::computeReadings);
      }

      private static String[] computeReadings(int codePoint) {
         String character = Character.toString(codePoint);
         if (!isHan(codePoint)) {
            return new String[]{character};
         }

         String variants = switch (codePoint) {
            case '重' -> "zhong chong";
            case '长', '長' -> "chang zhang";
            case '乐', '樂' -> "yue le";
            case '行' -> "xing hang";
            case '镐', '鎬' -> "gao hao";
            case '弹', '彈' -> "dan tan";
            case '调', '調' -> "diao tiao";
            case '薄' -> "bao bo";
            case '传', '傳' -> "chuan zhuan";
            case '露' -> "lu lou";
            case '模' -> "mo mu";
            case '栅', '柵' -> "zha shan";
            case '粘' -> "nian zhan";
            case '壳', '殼' -> "ke qiao";
            case '藏' -> "cang zang";
            case '落' -> "luo la lao";
            case '朝' -> "chao zhao";
            case '柏' -> "bai bo";
            case '地' -> "di de";
            case '角' -> "jiao jue";
            case '率' -> "lv shuai";
            case '便' -> "bian pian";
            case '堡' -> "bao pu bu";
            case '塞' -> "sai se";
            case '着', '著' -> "zhe zhuo zhao zhu";
            case '降' -> "jiang xiang";
            default -> {
               try {
                  yield normalize(HAN.join().transliterate(character));
               } catch (Throwable t) {
                  yield "";
               }
            }
         };
         StringBuilder extra = new StringBuilder();
         for (String variant : variants.split(" ")) {
            String normalized = normalize(variant);
            if (!normalized.isEmpty()) {
               if (extra.length() > 0) {
                  extra.append(' ');
               }

               extra.append(normalized);
            }
         }

         return extra.length() == 0 ? new String[]{character} : (character + " " + extra).split(" ");
      }

      private static String normalize(String text) {
         String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replace("u\u0308", "v");
         StringBuilder out = new StringBuilder(decomposed.length());
         decomposed.codePoints().filter(Character::isLetterOrDigit).forEach(out::appendCodePoint);
         return out.toString();
      }

      /**
       * Walks the units (one per character of the name) while consuming the query. A unit may
       * consume its literal character, a full reading, or the first letter of a reading. The match
       * succeeds as soon as the remaining input is a prefix of a reading, so a query may stop in
       * the middle of a name.
       */
      private static boolean match(String[][] units, String input) {
         int len = input.length();
         if (len == 0) {
            return false;
         }

         if (len <= 62) {
            return matchBits(units, input);
         }

         return matchArray(units, input);
      }

      /**
       * Bit-mask version of the matcher for the common short-query case. Bit {@code i} means
       * "the first {@code i} characters of the query are consumed by the current name suffix".
       * A fresh match may start at every name character, so queries match anywhere in the name
       * (for example {@code gao} finds {@code 铁镐}).
       */
      private static boolean matchBits(String[][] units, String input) {
         int len = input.length();
         long curr = 0L;
         for (String[] parts : units) {
            curr |= 1L;
            long next = 0L;
            long bits = curr;
            while (bits != 0L) {
               int i = Long.numberOfTrailingZeros(bits);
               bits &= bits - 1;
               char first = input.charAt(i);
               for (String part : parts) {
                  if (part.isEmpty() || part.charAt(0) != first) {
                     continue;
                  }

                  int remaining = len - i;
                  if (remaining <= part.length() && input.regionMatches(i, part, 0, remaining)) {
                     return true;
                  }

                  if (remaining > part.length() && input.startsWith(part, i)) {
                     next |= 1L << (i + part.length());
                  }

                  if (part.length() > 1 && part.charAt(0) < 128) {
                     next |= 1L << (i + 1);
                  }
               }
            }

            curr = next;
         }

         return false;
      }

      private static boolean matchArray(String[][] units, String input) {
         int len = input.length();
         boolean[] curr = new boolean[len + 1];
         boolean[] next = new boolean[len + 1];
         for (String[] parts : units) {
            curr[0] = true;
            java.util.Arrays.fill(next, false);
            for (int i = 0; i < len; i++) {
               if (!curr[i]) {
                  continue;
               }

               char first = input.charAt(i);
               for (String part : parts) {
                  if (part.isEmpty() || part.charAt(0) != first) {
                     continue;
                  }

                  int remaining = len - i;
                  if (remaining <= part.length() && input.regionMatches(i, part, 0, remaining)) {
                     return true;
                  }

                  if (remaining > part.length() && input.startsWith(part, i)) {
                     next[i + part.length()] = true;
                  }

                  if (part.length() > 1 && part.charAt(0) < 128) {
                     next[i + 1] = true;
                  }
               }
            }

            boolean[] swap = curr;
            curr = next;
            next = swap;
         }

         return false;
      }

      static final class Tree {
         private final List<String> names = new ArrayList<>();
         private final List<String> lowers = new ArrayList<>();
         private final List<@Nullable String[][]> tokenized = new ArrayList<>();
         private final List<Object> values = new ArrayList<>();

         void put(String name, Object value) {
            this.names.add(name);
            this.lowers.add(name.toLowerCase(Locale.ROOT));
            this.tokenized.add(null);
            this.values.add(value);
         }

         void search(String query, int size, IntConsumer sink) {
            String literal = query.toLowerCase(Locale.ROOT);
            boolean plain = isPlain(literal);
            String input = plain ? "" : normalize(literal);
            for (int i = 0; i < this.names.size(); i++) {
               Object value = this.values.get(i);
               if (!(value instanceof Integer index) || index < 0 || index >= size) {
                  continue;
               }

               String lower = this.lowers.get(i);
               boolean hit = lower.contains(literal);
               if (!hit && !plain && !input.isEmpty()) {
                  String[][] units = this.tokenized.get(i);
                  if (units == null) {
                     units = tokenize(lower);
                     this.tokenized.set(i, units);
                  }
                  hit = matchesUnits(units, input);
               }

               if (hit) {
                  sink.accept(index);
               }
            }
         }
      }
   }
}
