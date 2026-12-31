package dev.timeyea.creativeinv.menu.client.creative.search;

import dev.timeyea.creativeinv.menu.client.creative.CreativeGroupsConfig;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.CreativeModeTabRegistry;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Index over the search tab's display items. The snapshot is cheap; names, tags, mod keys
 * and the name pinyin tree are filled a slice at a time by {@link #advanceIndex(long)}, and
 * tooltip text is filled lazily by {@link #advanceTooltips(long)}. Both passes always leave
 * the already-indexed prefix queryable, so large modpacks stay responsive while they catch up.
 */
final class SearchCorpus {
   private final List<ItemStack> items;
   private final int size;
   private final String[] names;
   private final Map<String, BitSet> tags = new HashMap<>();
   private final Map<String, BitSet> mods = new HashMap<>();
   private final Map<String, Set<String>> modKeyCache = new HashMap<>();
   @Nullable
   private Object nameTree;
   private boolean indexStarted;
   private boolean indexComplete;
   private int indexProgress;
   @Nullable
   private volatile String[] tooltips;
   @Nullable
   private volatile Object tooltipTree;
   private boolean tooltipsStarted;
   private boolean tooltipsComplete;
   private int tooltipProgress;

   SearchCorpus(List<ItemStack> items) {
      this.items = items;
      this.size = items.size();
      this.names = new String[this.size];
      this.indexComplete = this.size == 0;
      this.tooltipsComplete = this.size == 0;
   }

   /**
    * Builds at most {@code budgetNanos} of the name/tag/mod index, always processing at
    * least one item when work remains. Returns true when any item was processed.
    */
   boolean advanceIndex(long budgetNanos) {
      if (this.indexComplete) {
         return false;
      }

      if (!this.indexStarted) {
         this.indexStarted = true;
         this.nameTree = Pinyin.newTreeSearcher();
      }

      long start = System.nanoTime();
      boolean progressed = false;
      while (this.indexProgress < this.size) {
         int index = this.indexProgress;
         this.indexItem(index);
         this.indexProgress = index + 1;
         progressed = true;
         if (System.nanoTime() - start >= budgetNanos) {
            break;
         }
      }

      if (this.indexProgress >= this.size) {
         this.indexComplete = true;
      }

      return progressed;
   }

   private void indexItem(int index) {
      ItemStack stack = this.items.get(index);
      if (stack == null || stack.isEmpty()) {
         this.names[index] = "";
         return;
      }

      ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
      String id = key.toString().toLowerCase(Locale.ROOT);
      String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
      this.names[index] = name + "\n" + id;
      if (this.nameTree != null) {
         Pinyin.put(this.nameTree, name, index);
      }

      for (String modKey : this.modKeys(key.getNamespace())) {
         this.mods.computeIfAbsent(modKey, ignored -> new BitSet(this.size)).set(index);
      }

      stack.getTags().forEach(tag -> {
         String tagKey = tag.location().toString().toLowerCase(Locale.ROOT);
         this.tags.computeIfAbsent(tagKey, ignored -> new BitSet(this.size)).set(index);
      });
   }

   boolean indexComplete() {
      return this.indexComplete;
   }

   int indexProgress() {
      return this.indexProgress;
   }

   int size() {
      return this.size;
   }

   List<ItemStack> items() {
      return this.items;
   }

   ItemStack item(int index) {
      return this.items.get(index);
   }

   BitSet match(SearchQuery.Term term) {
      return switch (term.prefix()) {
         case '@' -> this.matchMod(term.text());
         case '#' -> this.matchTag(term.text());
         case '$' -> this.matchTooltip(term.text());
         default -> this.matchPlain(term.text());
      };
   }

   private BitSet matchMod(String term) {
      BitSet out = new BitSet(this.size);
      String compact = compact(term);
      for (Map.Entry<String, BitSet> entry : this.mods.entrySet()) {
         String key = entry.getKey();
         if (key.contains(term) || key.contains(compact) || Pinyin.contains(key, term)) {
            out.or(entry.getValue());
         }
      }

      return out;
   }

   private BitSet matchTag(String term) {
      BitSet out = new BitSet(this.size);
      for (Map.Entry<String, BitSet> entry : this.tags.entrySet()) {
         if (entry.getKey().contains(term)) {
            out.or(entry.getValue());
         }
      }

      return out;
   }

   private BitSet matchPlain(String term) {
      BitSet out = new BitSet(this.size);
      int limit = this.indexProgress;
      for (int i = 0; i < limit; i++) {
         if (this.names[i].contains(term)) {
            out.set(i);
         }
      }

      if (this.nameTree != null) {
         Pinyin.search(this.nameTree, term, this.size, out::set);
      }

      return out;
   }

   private BitSet matchTooltip(String term) {
      if (!this.tooltipsStarted) {
         this.advanceTooltips(0L);
      }
      String[] tips = this.tooltips;
      if (tips == null) {
         return new BitSet(this.size);
      }

      int limit = this.tooltipProgress;
      BitSet out = new BitSet(this.size);
      for (int i = 0; i < limit; i++) {
         if (tips[i].contains(term)) {
            out.set(i);
         }
      }

      Object tree = this.tooltipTree;
      if (tree != null) {
         Pinyin.search(tree, term, this.size, out::set);
      }

      return out;
   }

   /**
    * Builds at most {@code budgetNanos} of the lazy tooltip index, always making progress
    * on at least one item when work remains. Returns true when any item was processed.
    */
   boolean advanceTooltips(long budgetNanos) {
      if (this.tooltipsComplete) {
         return false;
      }

      if (!this.tooltipsStarted) {
         this.tooltipsStarted = true;
         this.tooltips = new String[this.size];
         this.tooltipTree = Pinyin.available() ? Pinyin.newTreeSearcher() : null;
      }

      Minecraft mc = Minecraft.getInstance();
      TooltipFlag flag = TooltipFlag.Default.NORMAL.asCreative();
      long start = System.nanoTime();
      boolean progressed = false;
      while (this.tooltipProgress < this.size) {
         int index = this.tooltipProgress++;
         this.tooltips[index] = this.buildTooltip(this.items.get(index), mc, flag);
         this.putTooltipPinyin(index);
         progressed = true;
         if (System.nanoTime() - start >= budgetNanos) {
            break;
         }
      }

      if (this.tooltipProgress >= this.size) {
         this.tooltipsComplete = true;
      }

      return progressed;
   }

   boolean tooltipsComplete() {
      return this.tooltipsComplete;
   }

   private String buildTooltip(@Nullable ItemStack stack, Minecraft mc, TooltipFlag flag) {
      if (stack == null || stack.isEmpty()) {
         return "";
      }

      StringBuilder sb = new StringBuilder();
      for (Component line : stack.getTooltipLines(mc.player, flag)) {
         String text = ChatFormatting.stripFormatting(line.getString()).trim().toLowerCase(Locale.ROOT);
         if (!text.isEmpty()) {
            if (sb.length() > 0) {
               sb.append('\n');
            }

            sb.append(text);
         }
      }

      return sb.toString();
   }

   private void putTooltipPinyin(int index) {
      Object tree = this.tooltipTree;
      String tip = this.tooltips[index];
      if (tree == null || tip == null || tip.isEmpty()) {
         return;
      }

      if (tip.indexOf('\n') < 0) {
         Pinyin.put(tree, tip, index);
      } else {
         for (String line : tip.split("\n")) {
            if (!line.isEmpty()) {
               Pinyin.put(tree, line, index);
            }
         }
      }
   }

   private Set<String> modKeys(String namespace) {
      Set<String> cached = this.modKeyCache.get(namespace);
      if (cached != null) {
         return cached;
      }

      Set<String> keys = new LinkedHashSet<>();
      keys.add(namespace.toLowerCase(Locale.ROOT));
      ModList.get().getModContainerById(namespace).ifPresent(container -> {
         String display = container.getModInfo().getDisplayName();
         if (display != null && !display.isEmpty()) {
            addModName(keys, display);
         }
      });

      for (CreativeModeTab tab : CreativeModeTabRegistry.getSortedCreativeModeTabs()) {
         ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
         if (id != null && namespace.equals(id.getNamespace())) {
            String localized = tab.getDisplayName().getString();
            if (localized != null && !localized.isEmpty()) {
               addModName(keys, localized);
            }
         }
      }

      for (String alias : CreativeGroupsConfig.namesFor(namespace)) {
         if (alias != null && !alias.isEmpty()) {
            addModName(keys, alias);
         }
      }

      Set<String> result = Set.copyOf(keys);
      this.modKeyCache.put(namespace, result);
      return result;
   }

   private static void addModName(Set<String> keys, String display) {
      String lower = display.toLowerCase(Locale.ROOT);
      keys.add(lower);
      String compact = compact(lower);
      if (!compact.isEmpty()) {
         keys.add(compact);
      }

      String initials = initials(display);
      if (!initials.isEmpty()) {
         keys.add(initials);
      }
   }

   /** First letter of every word, like JEI's short mod names ("Just Enough Items" -> "jei"). */
   private static String initials(String display) {
      StringBuilder sb = new StringBuilder();
      for (String word : display.split("(?=[A-Z_-])|\\s+")) {
         if (!word.isEmpty()) {
            char c = word.charAt(0);
            if (Character.isLetterOrDigit(c)) {
               sb.append(c);
            }
         }
      }

      return sb.toString().toLowerCase(Locale.ROOT);
   }

   private static String compact(String text) {
      StringBuilder sb = new StringBuilder(text.length());
      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (!Character.isWhitespace(c)) {
            sb.append(c);
         }
      }

      return sb.toString();
   }
}
