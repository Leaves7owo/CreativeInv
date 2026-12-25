package dev.timeyea.creativeinv.menu.client.creative;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Pure ordering rules for the creative sidebar's first-level mod groups.
 * Kept free of Minecraft types so it can be unit tested.
 */
public final class ModOrder {
   private ModOrder() {
   }

   /** Drops blanks and duplicates without changing the relative order of the rest. */
   public static List<String> normalize(@Nullable List<String> order) {
      if (order == null || order.isEmpty()) {
         return List.of();
      }
      LinkedHashSet<String> out = new LinkedHashSet<>();
      for (String id : order) {
         if (id != null && !id.isBlank()) {
            out.add(id);
         }
      }
      return List.copyOf(out);
   }

   /**
    * Applies a stored group order to the groups known right now: stored groups come first in the
    * stored order, groups not present in the store follow in their default order.
    */
   public static List<String> apply(List<String> groups, @Nullable List<String> stored) {
      List<String> base = normalize(groups);
      if (base.isEmpty()) {
         return List.of();
      }
      List<String> out = new ArrayList<>(base.size());
      for (String id : normalize(stored)) {
         if (base.contains(id)) {
            out.add(id);
         }
      }
      for (String id : base) {
         if (!out.contains(id)) {
            out.add(id);
         }
      }
      return List.copyOf(out);
   }

   /**
    * Moves {@code moved} right after {@code after}; a null {@code after} moves it to the front.
    * Unknown ids leave the order unchanged.
    */
   public static List<String> movedAfter(@Nullable List<String> order, @Nullable String moved, @Nullable String after) {
      List<String> base = normalize(order);
      if (moved == null || !base.contains(moved)) {
         return base;
      }
      if (after != null && !base.contains(after)) {
         return base;
      }
      List<String> out = new ArrayList<>(base);
      out.remove(moved);
      if (after == null) {
         out.add(0, moved);
      } else {
         out.add(out.indexOf(after) + 1, moved);
      }
      return List.copyOf(out);
   }

   /** Moves {@code moved} to the end of the group order. Unknown ids leave the order unchanged. */
   public static List<String> movedToBack(@Nullable List<String> order, @Nullable String moved) {
      List<String> base = normalize(order);
      if (moved == null || !base.contains(moved)) {
         return base;
      }
      List<String> out = new ArrayList<>(base);
      out.remove(moved);
      out.add(moved);
      return List.copyOf(out);
   }

   /**
    * Case-insensitive picker match against a mod's display name and namespace. Whitespace splits
    * the query into tokens; every token must match either field.
    */
   public static boolean matches(@Nullable String name, @Nullable String namespace, @Nullable String query) {
      if (query == null || query.isBlank()) {
         return true;
      }
      String hayName = name == null ? "" : name.toLowerCase(Locale.ROOT);
      String hayNamespace = namespace == null ? "" : namespace.toLowerCase(Locale.ROOT);
      for (String token : query.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
         if (!hayName.contains(token) && !hayNamespace.contains(token)) {
            return false;
         }
      }
      return true;
   }
}
