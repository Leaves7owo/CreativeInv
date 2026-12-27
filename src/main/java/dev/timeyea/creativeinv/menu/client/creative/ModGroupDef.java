package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * One user-editable creative tab group. The definition owns an explicit, ordered list of tab ids;
 * custom groups use the {@code custom:<slug>} id prefix, while a definition without that prefix
 * overrides a namespace group (allowing foreign tabs to live in a default group).
 *
 * <p>The record is immutable and intentionally free of Minecraft types so grouping rules can be
 * unit tested.</p>
 */
public record ModGroupDef(String id, @Nullable String name, List<String> tabs) {
   public static final String CUSTOM_PREFIX = "custom:";
   /** Reserved id of the fallback bucket that always sits at the end of the group list. */
   public static final String UNGROUPED_ID = "@ungrouped";

   public ModGroupDef {
      String normalizedId = normalizeId(id);
      if (normalizedId == null) {
         throw new IllegalArgumentException("group id is required");
      }
      id = normalizedId;
      name = trimToNull(name);
      tabs = normalizeTabs(tabs);
   }

   public boolean custom() {
      return this.id.startsWith(CUSTOM_PREFIX);
   }

   @Nullable
   public String customId() {
      return this.custom() ? this.id.substring(CUSTOM_PREFIX.length()) : null;
   }

   public ModGroupDef withName(@Nullable String newName) {
      return new ModGroupDef(this.id, newName, this.tabs);
   }

   public ModGroupDef withTabs(@Nullable List<String> newTabs) {
      return new ModGroupDef(this.id, this.name, newTabs);
   }

   /** Normalizes an external group key such as {@code custom:foo} or a namespace. */
   @Nullable
   public static String normalizeId(@Nullable String raw) {
      String value = trimToNull(raw);
      if (value == null) {
         return null;
      }
      value = value.toLowerCase(Locale.ROOT);
      if (!value.startsWith(CUSTOM_PREFIX)) {
         return value;
      }
      String slug = value;
      while (slug.startsWith(CUSTOM_PREFIX)) {
         slug = slug.substring(CUSTOM_PREFIX.length());
      }
      slug = sanitizeSlug(slug);
      return CUSTOM_PREFIX + (slug.isEmpty() ? "group" : slug);
   }

   /** Namespace part of a tab id; malformed ids fall back to {@code minecraft}. */
   public static String namespaceOf(@Nullable String tabId) {
      if (tabId == null) {
         return "minecraft";
      }
      int colon = tabId.indexOf(':');
      if (colon <= 0) {
         return "minecraft";
      }
      return tabId.substring(0, colon);
   }

   public static List<String> normalizeTabs(@Nullable List<String> tabs) {
      if (tabs == null || tabs.isEmpty()) {
         return List.of();
      }
      Set<String> out = new LinkedHashSet<>();
      for (String tab : tabs) {
         String value = trimToNull(tab);
         if (value != null) {
            out.add(value.toLowerCase(Locale.ROOT));
         }
      }
      return List.copyOf(out);
   }

   private static String sanitizeSlug(String value) {
      StringBuilder sb = new StringBuilder();
      boolean dash = false;
      for (int i = 0; i < value.length() && sb.length() < 32; i++) {
         char c = value.charAt(i);
         if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') {
            sb.append(c);
            dash = false;
         } else if (sb.length() > 0 && !dash) {
            sb.append('-');
            dash = true;
         }
      }
      while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '-') {
         sb.setLength(sb.length() - 1);
      }
      return sb.toString();
   }

   @Nullable
   private static String trimToNull(@Nullable String value) {
      if (value == null) {
         return null;
      }
      String trimmed = value.trim();
      return trimmed.isEmpty() ? null : trimmed;
   }
}
