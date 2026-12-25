package dev.timeyea.creativeinv.core.screen.slot;

import dev.timeyea.creativeinv.core.theme.Skin;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

public enum Style {
   MODERN,
   VANILLA;

   public static Style parse(@Nullable String s, Style fallback) {
      if (s == null) {
         return fallback;
      } else {
         String v = s.trim().toUpperCase(Locale.ROOT);
         if (v.equals("VANILLA")) {
            return VANILLA;
         } else {
            return v.equals("MODERN") ? MODERN : fallback;
         }
      }
   }

   public static Style of(Skin skin) {
      return skin == Skin.VANILLA ? VANILLA : MODERN;
   }

   public Skin skin() {
      return this == VANILLA ? Skin.VANILLA : Skin.DARK;
   }

   public String key() {
      return this.name().toLowerCase(Locale.ROOT);
   }
}
